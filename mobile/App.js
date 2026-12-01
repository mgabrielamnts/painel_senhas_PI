import React, { useEffect, useRef, useState } from "react";
import { ActivityIndicator, NativeModules, Pressable, ScrollView, StatusBar, StyleSheet, Text, TextInput, View } from "react-native";
import { SafeAreaProvider, SafeAreaView } from "react-native-safe-area-context";
import { atendimentoEncerrado, consultarSenha, enderecoInicial, mensagemStatus, normalizarEndereco, retirarSenha } from "./src/api.mjs";

const COR = "#087f8c";

function Botao({ titulo, descricao, onPress, disabled, secundario = false }) {
    return (
        <Pressable accessibilityRole="button" disabled={disabled} onPress={onPress}
            style={({ pressed }) => [styles.botao, secundario && styles.secundario, (pressed || disabled) && { opacity: 0.65 }]}>
            <Text style={[styles.botaoTitulo, secundario && { color: COR }]}>{titulo}</Text>
            {descricao && <Text style={[styles.botaoDescricao, secundario && { color: "#47646a" }]}>{descricao}</Text>}
        </Pressable>
    );
}

function Painel() {
    const [enderecoPadrao] = useState(() => {
        const origem = NativeModules.SourceCode;
        const urlBundle = origem?.getConstants?.()?.scriptURL || origem?.scriptURL;
        return enderecoInicial(process.env.EXPO_PUBLIC_API_URL, urlBundle);
    });
    const [endereco, setEndereco] = useState(enderecoPadrao);
    const [servidor, setServidor] = useState(enderecoPadrao);
    const [numero, setNumero] = useState("");
    const [senha, setSenha] = useState(null);
    const [ocupado, setOcupado] = useState(false);
    const [erro, setErro] = useState("");
    const trava = useRef(false);
    const versao = useRef(0);

    async function executar(operacao) {
        if (trava.current) return;
        trava.current = true;
        setOcupado(true);
        setErro("");
        const atual = ++versao.current;
        try {
            const resultado = await operacao();
            if (atual === versao.current) {
                setSenha(resultado);
                setNumero(resultado.numero);
            }
        } catch (e) {
            if (atual === versao.current) setErro(e.message);
        } finally {
            trava.current = false;
            setOcupado(false);
        }
    }

    function conectar() {
        try {
            setServidor(normalizarEndereco(endereco));
            setErro("");
        } catch (e) { setErro(e.message); }
    }

    function voltar() {
        versao.current++;
        setSenha(null);
        setNumero("");
        setErro("");
    }

    // Acompanha a fila e a chamada até a conclusão do atendimento.
    useEffect(() => {
        if (!servidor || !senha || atendimentoEncerrado(senha.status)) return;
        let ativo = true;
        let consultando = false;
        const atual = versao.current;
        const atualizar = async () => {
            if (!ativo || consultando || trava.current) return;
            consultando = true;
            try {
                const dados = await consultarSenha(servidor, senha.numero);
                if (ativo && atual === versao.current) {
                    setSenha(dados);
                    setErro("");
                }
            } catch (e) {
                if (ativo && atual === versao.current) setErro(e.message);
            } finally { consultando = false; }
        };
        const timer = setInterval(atualizar, 4000);
        return () => { ativo = false; clearInterval(timer); };
    }, [servidor, senha?.numero, senha?.status]);

    return (
        <SafeAreaView style={styles.tela}>
            <StatusBar barStyle="light-content" backgroundColor={COR} />
            <View style={styles.cabecalho}>
                <View style={styles.logo}><Text style={styles.cruz}>+</Text></View>
                <View><Text style={styles.marca}>VIDA+</Text><Text style={styles.submarca}>SAÚDE</Text></View>
                {servidor ? <Text style={styles.etiqueta}>Autoatendimento</Text> : null}
            </View>
            <ScrollView contentContainerStyle={styles.conteudo} keyboardShouldPersistTaps="handled">
                {!servidor ? (
                    <View style={styles.cartao}>
                        <Text style={styles.titulo}>Conectar ao painel</Text>
                        <Text style={styles.paragrafo}>Configuração da unidade: informe o endereço do servidor apenas se a conexão automática não estiver disponível.</Text>
                        <TextInput accessibilityLabel="Endereço do servidor" style={styles.input} value={endereco}
                            onChangeText={setEndereco} autoCapitalize="none" autoCorrect={false} keyboardType="url"
                            placeholder="http://192.168.1.10:8080" placeholderTextColor="#657a80" />
                        <Botao titulo="Conectar" onPress={conectar} />
                    </View>
                ) : senha ? (
                    <View style={styles.cartao}>
                        <Text style={styles.rotulo}>SUA SENHA</Text>
                        <Text style={styles.numero}>{senha.numero}</Text>
                        <Text style={styles.paragrafo}>{senha.tipo === "NORMAL" ? "Atendimento normal" : "Atendimento preferencial"}</Text>
                        <View style={styles.status}><Text accessibilityLiveRegion="polite" style={styles.statusTexto}>{mensagemStatus(senha)}</Text></View>
                        {senha.status === "AGUARDANDO" && <Text style={styles.dado}>Posição na fila: {senha.posicaoNaFila}</Text>}
                        {senha.tempoEsperaSegundos != null && <Text style={styles.dado}>Tempo de espera: {Math.floor(senha.tempoEsperaSegundos / 60)}min {senha.tempoEsperaSegundos % 60}s</Text>}
                        {!atendimentoEncerrado(senha.status) && <Text style={styles.rodape}>Atualização automática a cada 4 segundos.</Text>}
                        <Botao titulo="Voltar ao início" secundario onPress={voltar} disabled={ocupado} />
                    </View>
                ) : (
                    <>
                        <Text style={styles.titulo}>Qual senha você precisa?</Text>
                        <Text style={styles.paragrafo}>Selecione o tipo de atendimento.</Text>
                        <Botao titulo="Atendimento normal" descricao="Para o público em geral" disabled={ocupado}
                            onPress={() => executar(() => retirarSenha(servidor, "NORMAL"))} />
                        <Botao titulo="Atendimento preferencial" descricao="Idosos, gestantes e pessoas com deficiência" disabled={ocupado} secundario
                            onPress={() => executar(() => retirarSenha(servidor, "PREFERENCIAL"))} />
                        <View style={styles.cartao}>
                            <Text style={styles.subtitulo}>Já tem uma senha?</Text>
                            <Text style={styles.paragrafo}>Consulte sua posição ou o guichê de atendimento.</Text>
                            <TextInput accessibilityLabel="Número da senha" style={styles.input} value={numero}
                                onChangeText={setNumero} autoCapitalize="characters" autoCorrect={false} placeholder="N001" placeholderTextColor="#657a80" />
                            <Botao titulo="Acompanhar senha" disabled={ocupado} onPress={() => executar(() => consultarSenha(servidor, numero))} />
                        </View>
                        <Pressable disabled={ocupado} onPress={() => { voltar(); setServidor(""); }}>
                            <Text style={styles.link}>Configurações da unidade</Text>
                        </Pressable>
                    </>
                )}
                {ocupado && <ActivityIndicator color={COR} size="large" />}
                {!!erro && <Text accessibilityLiveRegion="polite" style={styles.erro}>{erro}</Text>}
            </ScrollView>
        </SafeAreaView>
    );
}

export default function App() {
    return <SafeAreaProvider><Painel /></SafeAreaProvider>;
}

const styles = StyleSheet.create({
    tela: { flex: 1, backgroundColor: "#eef6f7" },
    cabecalho: { backgroundColor: COR, padding: 18, flexDirection: "row", alignItems: "center", gap: 10 },
    logo: { width: 42, height: 42, backgroundColor: "#fff", borderRadius: 12, alignItems: "center", justifyContent: "center" },
    cruz: { fontSize: 34, lineHeight: 38, fontWeight: "800", color: COR },
    marca: { color: "#fff", fontSize: 22, fontWeight: "800" },
    submarca: { color: "#fff", fontSize: 11, letterSpacing: 2 },
    etiqueta: { color: "#e1f8fa", fontSize: 12, marginLeft: "auto" },
    conteudo: { padding: 20, gap: 16, paddingBottom: 40 },
    titulo: { color: "#14343c", fontSize: 26, fontWeight: "800" },
    subtitulo: { color: "#14343c", fontSize: 19, fontWeight: "700" },
    paragrafo: { color: "#47646a", fontSize: 15, lineHeight: 22 },
    cartao: { backgroundColor: "#fff", borderRadius: 18, padding: 18, gap: 14, borderWidth: 1, borderColor: "#d8e8ea" },
    input: { borderWidth: 1, borderColor: "#a7c4c8", borderRadius: 10, minHeight: 50, padding: 12, color: "#14343c", fontSize: 16 },
    botao: { backgroundColor: COR, minHeight: 54, borderRadius: 12, padding: 16, justifyContent: "center", gap: 5, borderWidth: 1, borderColor: COR },
    secundario: { backgroundColor: "#fff" },
    botaoTitulo: { color: "#fff", fontSize: 18, fontWeight: "700", textAlign: "center" },
    botaoDescricao: { color: "#e4f6f6", fontSize: 13, textAlign: "center" },
    rotulo: { textAlign: "center", color: "#47646a", fontWeight: "700", letterSpacing: 2 },
    numero: { textAlign: "center", color: COR, fontSize: 64, fontWeight: "800" },
    status: { backgroundColor: "#d8f0e9", borderRadius: 12, padding: 15 },
    statusTexto: { color: "#164e40", textAlign: "center", fontWeight: "700", fontSize: 18 },
    dado: { color: "#14343c", fontSize: 17, fontWeight: "600" },
    rodape: { color: "#47646a", fontSize: 13 },
    link: { textAlign: "center", color: COR, fontSize: 15, fontWeight: "600", padding: 10 },
    erro: { backgroundColor: "#fce8e6", color: "#862c22", padding: 13, borderRadius: 10 }
});

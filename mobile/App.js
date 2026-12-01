import React, { useEffect, useRef, useState } from "react";
import AsyncStorage from "@react-native-async-storage/async-storage";
import { chaveHistorico, lerHistorico, guardarSenha, atualizarSenha } from "./src/historico.mjs";
import { ActivityIndicator, NativeModules, Pressable, ScrollView, StatusBar, StyleSheet, Text, TextInput, View } from "react-native";
import { SafeAreaProvider, SafeAreaView } from "react-native-safe-area-context";
import { atendimentoEncerrado, consultarSenha, enderecoInicial, mensagemStatus, normalizarEndereco, retirarSenha } from "./src/api.mjs";

const COR = "#087f8c";

function Botao({ titulo, descricao, icone, onPress, disabled, secundario = false, destaque = false }) {
    return (
        <Pressable accessibilityRole="button" disabled={disabled} onPress={onPress}
            style={({ pressed }) => [styles.botao, secundario && styles.secundario, destaque && styles.botaoDestaque, (pressed || disabled) && { opacity: 0.65 }]}>
            {icone && <Text accessible={false} style={[styles.icone, secundario && {color: COR}]}>{icone}</Text>}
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
    const [tela, setTela] = useState(enderecoPadrao ? "inicio" : "configuracao");
    const [numero, setNumero] = useState("");
    const [senha, setSenha] = useState(null);
    const [ocupado, setOcupado] = useState(false);
    const [erro, setErro] = useState("");
    const [historico, setHistorico] = useState([]);
    const [carregado, setCarregado] = useState(false);
    const [avisoHistorico, setAvisoHistorico] = useState("");
    const listaRef = useRef([]);
    const gravacoes = useRef(Promise.resolve());
    const trava = useRef(false);
    const versao = useRef(0);

    // Carrega somente o histórico desta unidade, salvo no próprio celular.
    useEffect(() => {
        let ativo = true;
        setCarregado(false);
        setAvisoHistorico("");
        listaRef.current = [];
        setHistorico([]);
        if (!servidor) return;
        const chave = chaveHistorico(servidor);
        gravacoes.current.then(() => AsyncStorage.getItem(chave)).then(valor => {
            if (!ativo) return;
            listaRef.current = lerHistorico(valor);
            setHistorico(listaRef.current);
            setCarregado(true);
        }).catch(() => {
            if (ativo) setAvisoHistorico("Não foi possível ler o histórico salvo. Reabra o aplicativo.");
        });
        return () => { ativo = false; };
    }, [servidor]);

    function salvarLista(lista) {
        if (!carregado || !servidor) return;
        listaRef.current = lista;
        setHistorico(lista);
        const chave = chaveHistorico(servidor);
        gravacoes.current = gravacoes.current.catch(() => {}).then(() =>
            AsyncStorage.setItem(chave, JSON.stringify(lista))
        ).catch(() => {
            setAvisoHistorico("Não foi possível salvar o histórico neste dispositivo.");
        });
    }

    async function executar(operacao, emitir = false) {
        if (trava.current) return;
        trava.current = true;
        setOcupado(true);
        setErro("");
        const atual = ++versao.current;
        try {
            const resultado = await operacao();
            if (atual === versao.current) {
                salvarLista(emitir ? guardarSenha(listaRef.current, resultado) : atualizarSenha(listaRef.current, resultado));
                setSenha(resultado);
                setNumero(resultado.numero);
                setTela("senha");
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
            setTela("inicio");
        } catch (e) { setErro(e.message); }
    }

    function voltar() {
        versao.current++;
        setSenha(null);
        setNumero("");
        setErro("");
        setTela(servidor ? "inicio" : "configuracao");
    }

    function abrirTela(destino) {
        if (trava.current) return;
        versao.current++;
        setSenha(null);
        setNumero("");
        setErro("");
        setTela(destino);
    }

    // Acompanha a fila e a chamada até a conclusão do atendimento.
    useEffect(() => {
        if (tela !== "senha" || !servidor || !senha || atendimentoEncerrado(senha.status)) return;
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
                    salvarLista(atualizarSenha(listaRef.current, dados));
                    setErro("");
                }
            } catch (e) {
                if (ativo && atual === versao.current) setErro(e.message);
            } finally { consultando = false; }
        };
        const timer = setInterval(atualizar, 4000);
        return () => { ativo = false; clearInterval(timer); };
    }, [tela, servidor, senha?.numero, senha?.status]);

    // Atualiza as senhas pessoais ao abrir a lista, sem gerar novas senhas.
    useEffect(() => {
        if (tela !== "historico" || !carregado || !servidor) return;
        let ativo = true;
        let consultando = false;
        const atualizar = async () => {
            if (!ativo || consultando || trava.current) return;
            consultando = true;
            const pendentes = listaRef.current.filter(s => !atendimentoEncerrado(s.status));
            const respostas = await Promise.allSettled(pendentes.map(s => consultarSenha(servidor, s.numero)));
            if (ativo && !trava.current) {
                let lista = listaRef.current;
                respostas.forEach(r => { if (r.status === "fulfilled") lista = atualizarSenha(lista, r.value); });
                if (respostas.some(r => r.status === "fulfilled")) salvarLista(lista);
                setErro(respostas.some(r => r.status === "rejected")
                    ? "Algumas senhas não puderam ser atualizadas. Exibindo a última situação salva." : "");
            }
            consultando = false;
        };
        atualizar();
        const timer = setInterval(atualizar, 4000);
        return () => { ativo = false; clearInterval(timer); };
    }, [tela, carregado, servidor]);

    return (
        <SafeAreaView style={styles.tela}>
            <StatusBar barStyle="dark-content" backgroundColor="#eef6f7" />
            <View style={styles.cabecalho}>
                <View style={styles.logo}><Text style={styles.cruz}>+</Text></View>
                <View><Text style={styles.marca}>VIDA+</Text><Text style={styles.submarca}>SAÚDE</Text></View>
                <Pressable accessibilityLabel="Configurações da unidade" accessibilityRole="button"
                    hitSlop={8} style={styles.config} disabled={ocupado}
                    onPress={() => { setEndereco(servidor || enderecoPadrao); abrirTela("configuracao"); }}>
                    <Text style={styles.configIcone}>⚙</Text>
                </Pressable>
            </View>

            {tela === "inicio" && (
                <Pressable accessibilityRole="button" style={styles.consultaTopo} disabled={ocupado}
                    onPress={() => abrirTela("historico")}>
                    <Text style={styles.consultaIcone}>☷</Text>
                    <Text style={styles.consultaTexto}>Minhas senhas</Text>
                    <Text style={styles.seta}>›</Text>
                </Pressable>
            )}

            <ScrollView contentContainerStyle={[styles.conteudo, tela === "inicio" && styles.conteudoInicio]}
                keyboardShouldPersistTaps="handled">
                {tela === "configuracao" ? (
                    <View style={styles.cartao}>
                        <Text style={styles.titulo}>Configurações da unidade</Text>
                        <Text style={styles.paragrafo}>Uso do responsável pelo sistema. Informe o endereço do servidor na rede local.</Text>
                        <TextInput accessibilityLabel="Endereço do servidor" style={styles.input} value={endereco}
                            onChangeText={setEndereco} autoCapitalize="none" autoCorrect={false} keyboardType="url"
                            placeholder="http://192.168.1.10:8080" placeholderTextColor="#657a80" />
                        <Botao titulo="Salvar endereço" onPress={conectar} />
                        {!!servidor && <Botao titulo="Voltar" secundario onPress={voltar} />}
                    </View>
                ) : tela === "historico" ? (
                    <View style={styles.cartao}>
                        <Text style={styles.titulo}>Minhas senhas</Text>
                        <Text style={styles.paragrafo}>Senhas retiradas neste aplicativo. Toque para acompanhar.</Text>
                        {!carregado && !avisoHistorico && <ActivityIndicator color={COR} />}
                        {carregado && historico.length === 0 && <Text style={styles.paragrafo}>Você ainda não retirou nenhuma senha neste aplicativo.</Text>}
                        {historico.map(item => (
                            <Pressable key={item.numero} accessibilityRole="button" disabled={ocupado}
                                onPress={() => executar(() => consultarSenha(servidor, item.numero))}
                                style={styles.itemHistorico}>
                                <View style={{flex: 1, gap: 4}}>
                                    <Text style={styles.numeroHistorico}>{item.numero}</Text>
                                    <Text style={styles.paragrafo}>{item.tipo === "NORMAL" ? "Normal" : "Preferencial"}</Text>
                                    <Text style={styles.situacaoHistorico}>{mensagemStatus(item)}</Text>
                                </View>
                                <Text style={styles.seta}>›</Text>
                            </Pressable>
                        ))}
                        <Botao titulo="Consultar outra senha" secundario disabled={ocupado} onPress={() => abrirTela("consulta")} />
                        <Botao titulo="Voltar ao início" secundario disabled={ocupado} onPress={voltar} />
                    </View>
                ) : tela === "consulta" ? (
                    <View style={styles.cartao}>
                        <Text style={styles.titulo}>Acompanhar senha</Text>
                        <Text style={styles.paragrafo}>Informe o número da senha que você já retirou.</Text>
                        <TextInput accessibilityLabel="Número da senha" style={styles.input} value={numero}
                            onChangeText={setNumero} autoCapitalize="characters" autoCorrect={false}
                            placeholder="N001 ou P001" placeholderTextColor="#657a80"
                            returnKeyType="search" onSubmitEditing={() => executar(() => consultarSenha(servidor, numero))} />
                        <Botao titulo="Consultar senha" disabled={ocupado} onPress={() => executar(() => consultarSenha(servidor, numero))} />
                        <Botao titulo="Voltar ao início" secundario onPress={voltar} disabled={ocupado} />
                    </View>
                ) : tela === "senha" && senha ? (
                    <View style={styles.cartao}>
                        <Text style={styles.rotulo}>SUA SENHA</Text>
                        <Text style={styles.numero}>{senha.numero}</Text>
                        <Text style={[styles.paragrafo, styles.centralizado]}>{senha.tipo === "NORMAL" ? "Atendimento normal" : "Atendimento preferencial"}</Text>
                        <View style={styles.status}><Text accessibilityLiveRegion="polite" style={styles.statusTexto}>{mensagemStatus(senha)}</Text></View>
                        {senha.status === "AGUARDANDO" && <Text style={styles.dado}>Posição na fila: {senha.posicaoNaFila}</Text>}
                        {senha.tempoEsperaSegundos != null && <Text style={styles.dado}>Tempo de espera: {Math.floor(senha.tempoEsperaSegundos / 60)}min {senha.tempoEsperaSegundos % 60}s</Text>}
                        {!atendimentoEncerrado(senha.status) && <Text style={styles.rodape}>Sua senha é atualizada automaticamente. Aguarde sua chamada.</Text>}
                        <Botao titulo="Voltar ao início" secundario onPress={voltar} disabled={ocupado} />
                    </View>
                ) : (
                    <View style={styles.acoesPrincipais}>
                        <Text style={styles.rotulo}>AUTOATENDIMENTO</Text>
                        <Text style={[styles.titulo, styles.centralizado]}>Bem-vindo!</Text>
                        <Text style={[styles.paragrafo, styles.centralizado]}>Selecione o tipo de atendimento para retirar sua senha.</Text>
                        <Botao titulo="Atendimento normal" icone="👤" descricao="Para o público em geral" destaque disabled={ocupado || !carregado}
                            onPress={() => executar(() => retirarSenha(servidor, "NORMAL"), true)} />
                        <Botao titulo="Atendimento preferencial" icone="♿" descricao="Idosos, gestantes e pessoas com deficiência" destaque disabled={ocupado || !carregado} secundario
                            onPress={() => executar(() => retirarSenha(servidor, "PREFERENCIAL"), true)} />
                    </View>
                )}
                {ocupado && <ActivityIndicator color={COR} size="large" />}
                {!!erro && <Text accessibilityLiveRegion="polite" style={styles.erro}>{erro}</Text>}
                {!!avisoHistorico && <Text accessibilityLiveRegion="polite" style={styles.erro}>{avisoHistorico}</Text>}
            </ScrollView>
            <Text style={styles.rodapeTela}>Vida+ Saúde • Atendimento</Text>
        </SafeAreaView>
    );
}

export default function App() {
    return <SafeAreaProvider><Painel /></SafeAreaProvider>;
}

const styles = StyleSheet.create({
    tela: { flex: 1, backgroundColor: "#eef6f7" },
    cabecalho: { backgroundColor: COR, paddingHorizontal: 20, paddingVertical: 12, flexDirection: "row", alignItems: "center", gap: 10 },
    logo: { width: 42, height: 42, backgroundColor: "#fff", borderRadius: 12, alignItems: "center", justifyContent: "center" },
    cruz: { fontSize: 34, lineHeight: 38, fontWeight: "800", color: COR },
    marca: { color: "#fff", fontSize: 22, fontWeight: "800" },
    submarca: { color: "#fff", fontSize: 11, letterSpacing: 2 },
    config: { marginLeft: "auto", width: 44, height: 44, alignItems: "center", justifyContent: "center" },
    configIcone: { color: "#fff", fontSize: 25 },
    consultaTopo: { backgroundColor: "#fff", minHeight: 56, paddingHorizontal: 20, flexDirection: "row", alignItems: "center", gap: 10, borderBottomWidth: 1, borderColor: "#d8e8ea" },
    consultaIcone: { color: COR, fontSize: 26 },
    consultaTexto: { color: COR, fontSize: 15, fontWeight: "700", flex: 1 },
    seta: { color: COR, fontSize: 26 },
    conteudo: { padding: 20, gap: 16, paddingBottom: 24, flexGrow: 1 },
    conteudoInicio: { justifyContent: "center" },
    acoesPrincipais: { gap: 16, width: "100%", maxWidth: 520, alignSelf: "center" },
    centralizado: { textAlign: "center" },
    titulo: { color: "#14343c", fontSize: 26, fontWeight: "800" },
    subtitulo: { color: "#14343c", fontSize: 19, fontWeight: "700" },
    paragrafo: { color: "#47646a", fontSize: 15, lineHeight: 22 },
    cartao: { backgroundColor: "#fff", borderRadius: 18, padding: 18, gap: 14, borderWidth: 1, borderColor: "#d8e8ea" },
    input: { borderWidth: 1, borderColor: "#a7c4c8", borderRadius: 10, minHeight: 50, padding: 12, color: "#14343c", fontSize: 16 },
    botao: { backgroundColor: COR, minHeight: 54, borderRadius: 12, padding: 16, justifyContent: "center", gap: 5, borderWidth: 1, borderColor: COR },
    secundario: { backgroundColor: "#fff" },
    botaoDestaque: { minHeight: 132, borderRadius: 18, padding: 18 },
    icone: { fontSize: 28, color: "#fff", textAlign: "center" },
    botaoTitulo: { color: "#fff", fontSize: 18, fontWeight: "700", textAlign: "center" },
    botaoDescricao: { color: "#e4f6f6", fontSize: 13, textAlign: "center" },
    rotulo: { textAlign: "center", color: "#47646a", fontWeight: "700", letterSpacing: 2 },
    numero: { textAlign: "center", color: COR, fontSize: 64, fontWeight: "800" },
    status: { backgroundColor: "#d8f0e9", borderRadius: 12, padding: 15 },
    statusTexto: { color: "#164e40", textAlign: "center", fontWeight: "700", fontSize: 18 },
    dado: { color: "#14343c", fontSize: 17, fontWeight: "600" },
    rodape: { color: "#47646a", fontSize: 13 },
    itemHistorico: { flexDirection: "row", alignItems: "center", borderWidth: 1, borderColor: "#d8e8ea", borderRadius: 12, padding: 14, backgroundColor: "#f6fafb" },
    numeroHistorico: { color: COR, fontSize: 27, fontWeight: "800" },
    situacaoHistorico: { color: "#164e40", fontSize: 14, fontWeight: "600" },
    rodapeTela: { color: "#47646a", fontSize: 12, textAlign: "center", padding: 12 },
    erro: { backgroundColor: "#fce8e6", color: "#862c22", padding: 13, borderRadius: 10 }
});

package com.coxitas.projetoapijava.model;

import com.coxitas.projetoapijava.model.enums.AcaoTomada;
import com.coxitas.projetoapijava.model.enums.NivelSeveridade;
import com.coxitas.projetoapijava.model.enums.OrigemLog;
import com.coxitas.projetoapijava.model.enums.Protocolo;
import com.coxitas.projetoapijava.model.enums.TipoAtaque;
import com.coxitas.projetoapijava.model.enums.TipoPacote;
import com.coxitas.projetoapijava.model.enums.TipoTrafego;
import com.coxitas.projetoapijava.model.enums.ValorCsv;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Representa uma linha do arquivo cybersecurity_attacks.csv (25 colunas).
 * Os atributos são privados (encapsulamento) e acessados por getters/setters.
 */
@Entity
@Table(name = "ataque_cibernetico",
        uniqueConstraints = @UniqueConstraint(name = "uk_ataque_cibernetico_hash", columnNames = "hash_registro"))
public class AtaqueCibernetico {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "ataque_cibernetico_seq")
    @SequenceGenerator(name = "ataque_cibernetico_seq", sequenceName = "ataque_cibernetico_seq", allocationSize = 100)
    private Long id;

    /**
     * SHA-256 do conteúdo das 25 colunas. Registros com o mesmo conteúdo têm o mesmo hash;
     * a restrição UNIQUE garante que uma nova importação não duplique dados (idempotência).
     */
    @Column(name = "hash_registro", nullable = false, length = 64, updatable = false)
    private String hashRegistro;

    /** Exclusão lógica: preenchido quando o registro é excluído; {@code null} = registro ativo. */
    @Column(name = "excluido_em")
    private LocalDateTime excluidoEm;

    /** CSV: "Timestamp" */
    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    /** CSV: "Source IP Address" */
    @Column(name = "ip_origem", nullable = false, length = 45)
    private String ipOrigem;

    /** CSV: "Destination IP Address" */
    @Column(name = "ip_destino", nullable = false, length = 45)
    private String ipDestino;

    /** CSV: "Source Port" */
    @Column(name = "porta_origem", nullable = false)
    private Integer portaOrigem;

    /** CSV: "Destination Port" */
    @Column(name = "porta_destino", nullable = false)
    private Integer portaDestino;

    /** CSV: "Protocol" */
    @Enumerated(EnumType.STRING)
    @Column(name = "protocolo", nullable = false, length = 10)
    private Protocolo protocolo;

    /** CSV: "Packet Length" */
    @Column(name = "tamanho_pacote", nullable = false)
    private Integer tamanhoPacote;

    /** CSV: "Packet Type" */
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_pacote", nullable = false, length = 10)
    private TipoPacote tipoPacote;

    /** CSV: "Traffic Type" */
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_trafego", nullable = false, length = 10)
    private TipoTrafego tipoTrafego;

    /** CSV: "Payload Data" */
    @Column(name = "dados_payload", length = 1000)
    private String dadosPayload;

    /** CSV: "Malware Indicators" */
    @Column(name = "indicadores_malware", length = 50)
    private String indicadoresMalware;

    /** CSV: "Anomaly Scores" */
    @Column(name = "pontuacao_anomalia", nullable = false)
    private Double pontuacaoAnomalia;

    /** CSV: "Alerts/Warnings" */
    @Column(name = "alertas_avisos", length = 50)
    private String alertasAvisos;

    /** CSV: "Attack Type" */
    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_ataque", nullable = false, length = 20)
    private TipoAtaque tipoAtaque;

    /** CSV: "Attack Signature" */
    @Column(name = "assinatura_ataque", length = 50)
    private String assinaturaAtaque;

    /** CSV: "Action Taken" */
    @Enumerated(EnumType.STRING)
    @Column(name = "acao_tomada", nullable = false, length = 20)
    private AcaoTomada acaoTomada;

    /** CSV: "Severity Level" */
    @Enumerated(EnumType.STRING)
    @Column(name = "nivel_severidade", nullable = false, length = 10)
    private NivelSeveridade nivelSeveridade;

    /** CSV: "User Information" */
    @Column(name = "informacoes_usuario", length = 100)
    private String informacoesUsuario;

    /** CSV: "Device Information" */
    @Column(name = "informacoes_dispositivo", length = 500)
    private String informacoesDispositivo;

    /** CSV: "Network Segment" */
    @Column(name = "segmento_rede", length = 50)
    private String segmentoRede;

    /** CSV: "Geo-location Data" */
    @Column(name = "geolocalizacao", length = 150)
    private String geolocalizacao;

    /** CSV: "Proxy Information" */
    @Column(name = "informacoes_proxy", length = 45)
    private String informacoesProxy;

    /** CSV: "Firewall Logs" */
    @Column(name = "logs_firewall", length = 50)
    private String logsFirewall;

    /** CSV: "IDS/IPS Alerts" */
    @Column(name = "alertas_ids_ips", length = 50)
    private String alertasIdsIps;

    /** CSV: "Log Source" */
    @Enumerated(EnumType.STRING)
    @Column(name = "origem_log", nullable = false, length = 20)
    private OrigemLog origemLog;

    /** Construtor exigido pelo JPA/Hibernate. */
    protected AtaqueCibernetico() {
    }

    /** Construtor completo com as 25 colunas do CSV (na mesma ordem do arquivo). */
    public AtaqueCibernetico(LocalDateTime dataHora,
                             String ipOrigem,
                             String ipDestino,
                             Integer portaOrigem,
                             Integer portaDestino,
                             Protocolo protocolo,
                             Integer tamanhoPacote,
                             TipoPacote tipoPacote,
                             TipoTrafego tipoTrafego,
                             String dadosPayload,
                             String indicadoresMalware,
                             Double pontuacaoAnomalia,
                             String alertasAvisos,
                             TipoAtaque tipoAtaque,
                             String assinaturaAtaque,
                             AcaoTomada acaoTomada,
                             NivelSeveridade nivelSeveridade,
                             String informacoesUsuario,
                             String informacoesDispositivo,
                             String segmentoRede,
                             String geolocalizacao,
                             String informacoesProxy,
                             String logsFirewall,
                             String alertasIdsIps,
                             OrigemLog origemLog) {
        this.dataHora = dataHora;
        this.ipOrigem = ipOrigem;
        this.ipDestino = ipDestino;
        this.portaOrigem = portaOrigem;
        this.portaDestino = portaDestino;
        this.protocolo = protocolo;
        this.tamanhoPacote = tamanhoPacote;
        this.tipoPacote = tipoPacote;
        this.tipoTrafego = tipoTrafego;
        this.dadosPayload = dadosPayload;
        this.indicadoresMalware = indicadoresMalware;
        this.pontuacaoAnomalia = pontuacaoAnomalia;
        this.alertasAvisos = alertasAvisos;
        this.tipoAtaque = tipoAtaque;
        this.assinaturaAtaque = assinaturaAtaque;
        this.acaoTomada = acaoTomada;
        this.nivelSeveridade = nivelSeveridade;
        this.informacoesUsuario = informacoesUsuario;
        this.informacoesDispositivo = informacoesDispositivo;
        this.segmentoRede = segmentoRede;
        this.geolocalizacao = geolocalizacao;
        this.informacoesProxy = informacoesProxy;
        this.logsFirewall = logsFirewall;
        this.alertasIdsIps = alertasIdsIps;
        this.origemLog = origemLog;
    }

    public Long getId() {
        return id;
    }

    public String getHashRegistro() {
        return hashRegistro;
    }

    /**
     * Preenche o hash ao inserir. Ele identifica o conteúdo de ORIGEM do registro e não muda em
     * atualizações: assim, reimportar o CSV não recria um registro que foi editado pela API.
     */
    @PrePersist
    void preencherHash() {
        if (hashRegistro == null) {
            this.hashRegistro = calcularHash();
        }
    }

    public LocalDateTime getExcluidoEm() {
        return excluidoEm;
    }

    public boolean isExcluido() {
        return excluidoEm != null;
    }

    /** Exclusão lógica: o registro continua no banco, mas deixa de aparecer nas consultas. */
    public void excluir() {
        this.excluidoEm = LocalDateTime.now();
    }

    public void restaurar() {
        this.excluidoEm = null;
    }

    /**
     * Calcula o SHA-256 (hexadecimal) dos 25 campos, na ordem do CSV. Campos nulos contam como vazio.
     * Enums entram pelo valor do CSV ({@link ValorCsv#getValorCsv()}), e não por {@code toString()}/{@code name()}:
     * o hash precisa ser estável, senão uma mudança de código faria a reimportação duplicar todo o banco.
     */
    public String calcularHash() {
        String conteudo = Stream.of(dataHora, ipOrigem, ipDestino, portaOrigem, portaDestino, protocolo,
                        tamanhoPacote, tipoPacote, tipoTrafego, dadosPayload, indicadoresMalware,
                        pontuacaoAnomalia, alertasAvisos, tipoAtaque, assinaturaAtaque, acaoTomada,
                        nivelSeveridade, informacoesUsuario, informacoesDispositivo, segmentoRede,
                        geolocalizacao, informacoesProxy, logsFirewall, alertasIdsIps, origemLog)
                .map(v -> v instanceof ValorCsv e ? e.getValorCsv() : Objects.toString(v, ""))
                .collect(Collectors.joining("\u001F")); // separador que não aparece nos dados
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(conteudo.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }

    public LocalDateTime getDataHora() {
        return dataHora;
    }

    public void setDataHora(LocalDateTime dataHora) {
        this.dataHora = dataHora;
    }

    public String getIpOrigem() {
        return ipOrigem;
    }

    public void setIpOrigem(String ipOrigem) {
        this.ipOrigem = ipOrigem;
    }

    public String getIpDestino() {
        return ipDestino;
    }

    public void setIpDestino(String ipDestino) {
        this.ipDestino = ipDestino;
    }

    public Integer getPortaOrigem() {
        return portaOrigem;
    }

    public void setPortaOrigem(Integer portaOrigem) {
        this.portaOrigem = portaOrigem;
    }

    public Integer getPortaDestino() {
        return portaDestino;
    }

    public void setPortaDestino(Integer portaDestino) {
        this.portaDestino = portaDestino;
    }

    public Protocolo getProtocolo() {
        return protocolo;
    }

    public void setProtocolo(Protocolo protocolo) {
        this.protocolo = protocolo;
    }

    public Integer getTamanhoPacote() {
        return tamanhoPacote;
    }

    public void setTamanhoPacote(Integer tamanhoPacote) {
        this.tamanhoPacote = tamanhoPacote;
    }

    public TipoPacote getTipoPacote() {
        return tipoPacote;
    }

    public void setTipoPacote(TipoPacote tipoPacote) {
        this.tipoPacote = tipoPacote;
    }

    public TipoTrafego getTipoTrafego() {
        return tipoTrafego;
    }

    public void setTipoTrafego(TipoTrafego tipoTrafego) {
        this.tipoTrafego = tipoTrafego;
    }

    public String getDadosPayload() {
        return dadosPayload;
    }

    public void setDadosPayload(String dadosPayload) {
        this.dadosPayload = dadosPayload;
    }

    public String getIndicadoresMalware() {
        return indicadoresMalware;
    }

    public void setIndicadoresMalware(String indicadoresMalware) {
        this.indicadoresMalware = indicadoresMalware;
    }

    public Double getPontuacaoAnomalia() {
        return pontuacaoAnomalia;
    }

    public void setPontuacaoAnomalia(Double pontuacaoAnomalia) {
        this.pontuacaoAnomalia = pontuacaoAnomalia;
    }

    public String getAlertasAvisos() {
        return alertasAvisos;
    }

    public void setAlertasAvisos(String alertasAvisos) {
        this.alertasAvisos = alertasAvisos;
    }

    public TipoAtaque getTipoAtaque() {
        return tipoAtaque;
    }

    public void setTipoAtaque(TipoAtaque tipoAtaque) {
        this.tipoAtaque = tipoAtaque;
    }

    public String getAssinaturaAtaque() {
        return assinaturaAtaque;
    }

    public void setAssinaturaAtaque(String assinaturaAtaque) {
        this.assinaturaAtaque = assinaturaAtaque;
    }

    public AcaoTomada getAcaoTomada() {
        return acaoTomada;
    }

    public void setAcaoTomada(AcaoTomada acaoTomada) {
        this.acaoTomada = acaoTomada;
    }

    public NivelSeveridade getNivelSeveridade() {
        return nivelSeveridade;
    }

    public void setNivelSeveridade(NivelSeveridade nivelSeveridade) {
        this.nivelSeveridade = nivelSeveridade;
    }

    public String getInformacoesUsuario() {
        return informacoesUsuario;
    }

    public void setInformacoesUsuario(String informacoesUsuario) {
        this.informacoesUsuario = informacoesUsuario;
    }

    public String getInformacoesDispositivo() {
        return informacoesDispositivo;
    }

    public void setInformacoesDispositivo(String informacoesDispositivo) {
        this.informacoesDispositivo = informacoesDispositivo;
    }

    public String getSegmentoRede() {
        return segmentoRede;
    }

    public void setSegmentoRede(String segmentoRede) {
        this.segmentoRede = segmentoRede;
    }

    public String getGeolocalizacao() {
        return geolocalizacao;
    }

    public void setGeolocalizacao(String geolocalizacao) {
        this.geolocalizacao = geolocalizacao;
    }

    public String getInformacoesProxy() {
        return informacoesProxy;
    }

    public void setInformacoesProxy(String informacoesProxy) {
        this.informacoesProxy = informacoesProxy;
    }

    public String getLogsFirewall() {
        return logsFirewall;
    }

    public void setLogsFirewall(String logsFirewall) {
        this.logsFirewall = logsFirewall;
    }

    public String getAlertasIdsIps() {
        return alertasIdsIps;
    }

    public void setAlertasIdsIps(String alertasIdsIps) {
        this.alertasIdsIps = alertasIdsIps;
    }

    public OrigemLog getOrigemLog() {
        return origemLog;
    }

    public void setOrigemLog(OrigemLog origemLog) {
        this.origemLog = origemLog;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AtaqueCibernetico outro)) return false;
        return id != null && id.equals(outro.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }

    @Override
    public String toString() {
        return "AtaqueCibernetico{" +
                "id=" + id +
                ", dataHora=" + dataHora +
                ", ipOrigem='" + ipOrigem + '\'' +
                ", ipDestino='" + ipDestino + '\'' +
                ", protocolo=" + protocolo +
                ", tipoAtaque=" + tipoAtaque +
                ", nivelSeveridade=" + nivelSeveridade +
                ", acaoTomada=" + acaoTomada +
                '}';
    }
}

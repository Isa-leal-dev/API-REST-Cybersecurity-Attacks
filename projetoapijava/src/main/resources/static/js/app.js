/*
 * Página web que consome a API REST de ataques cibernéticos.
 * - Autenticação JWT: POST /api/auth/login devolve um token, guardado só nesta aba (sessionStorage)
 *   e enviado em todas as chamadas como "Authorization: Bearer <token>"
 * - Textos traduzidos vindos de GET /api/i18n (Java ResourceBundle)
 * - Mensagens de erro da API já chegam traduzidas (Accept-Language)
 * - Três abas (#painel, #ataques, #relatorios) que compartilham a mesma barra de filtros
 * - Gráficos em SVG montados à mão (sem biblioteca e sem innerHTML)
 */
(() => {
  'use strict';

  // ------------------------------------------------------------------ constantes

  const ENUMS = {
    TipoAtaque: ['MALWARE', 'DDOS', 'INTRUSAO'],
    NivelSeveridade: ['BAIXO', 'MEDIO', 'ALTO'],
    Protocolo: ['TCP', 'UDP', 'ICMP'],
    AcaoTomada: ['REGISTRADO', 'BLOQUEADO', 'IGNORADO'],
    TipoPacote: ['DADOS', 'CONTROLE'],
    TipoTrafego: ['DNS', 'HTTP', 'FTP'],
    OrigemLog: ['SERVIDOR', 'FIREWALL'],
    Situacao: ['ATIVOS', 'EXCLUIDOS', 'TODOS'],
  };

  /** Colunas da tabela (campo, tipo de exibição). */
  const COLUNAS = [
    ['id', 'id'], ['dataHora', 'data'], ['ipOrigem', 'ip'], ['ipDestino', 'ip'], ['protocolo', 'enum:Protocolo'],
    ['tipoAtaque', 'enum:TipoAtaque'], ['nivelSeveridade', 'sev'], ['acaoTomada', 'enum:AcaoTomada'],
    ['pontuacaoAnomalia', 'num'],
  ];

  /** Campos do formulário de criação/edição (nome, tipo, obrigatório, extra). */
  const CAMPOS_FORM = [
    ['dataHora', 'datetime', true], ['ipOrigem', 'text', true], ['ipDestino', 'text', true],
    ['portaOrigem', 'int', true, { min: 0, max: 65535 }], ['portaDestino', 'int', true, { min: 0, max: 65535 }],
    ['protocolo', 'enum:Protocolo', true], ['tamanhoPacote', 'int', true, { min: 1, max: 65535 }],
    ['tipoPacote', 'enum:TipoPacote', true], ['tipoTrafego', 'enum:TipoTrafego', true],
    ['tipoAtaque', 'enum:TipoAtaque', true], ['nivelSeveridade', 'enum:NivelSeveridade', true],
    ['acaoTomada', 'enum:AcaoTomada', true], ['pontuacaoAnomalia', 'decimal', true, { min: 0, max: 100, step: 0.01 }],
    ['origemLog', 'enum:OrigemLog', true], ['assinaturaAtaque', 'text'], ['indicadoresMalware', 'text'],
    ['alertasAvisos', 'text'], ['alertasIdsIps', 'text'], ['logsFirewall', 'text'], ['segmentoRede', 'text'],
    ['informacoesUsuario', 'text'], ['geolocalizacao', 'text'], ['informacoesProxy', 'text'],
    ['informacoesDispositivo', 'text', false, { largo: true }], ['dadosPayload', 'textarea', false, { largo: true }],
  ];

  const ORDEM_DETALHES = ['dataHora', 'ipOrigem', 'portaOrigem', 'ipDestino', 'portaDestino', 'protocolo',
    'tamanhoPacote', 'tipoPacote', 'tipoTrafego', 'tipoAtaque', 'assinaturaAtaque', 'nivelSeveridade',
    'acaoTomada', 'pontuacaoAnomalia', 'indicadoresMalware', 'alertasAvisos', 'alertasIdsIps', 'logsFirewall',
    'origemLog', 'segmentoRede', 'geolocalizacao', 'informacoesProxy', 'informacoesUsuario',
    'informacoesDispositivo', 'dadosPayload', 'excluidoEm'];

  const ENUM_DO_CAMPO = Object.fromEntries(
    CAMPOS_FORM.filter(([, tipo]) => tipo.startsWith('enum:')).map(([nome, tipo]) => [nome, tipo.slice(5)]));

  const VISTAS = ['painel', 'ataques', 'relatorios'];

  /** Severidade é ordinal: da menos para a mais severa (mesma ordem das cores --sev-*). */
  const SEVERIDADES = [['BAIXO', 'severidadeBaixa'], ['MEDIO', 'severidadeMedia'], ['ALTO', 'severidadeAlta']];

  /** Cartões de distribuição do painel: dimensão da API → enum usado para traduzir os valores. */
  const DIMENSOES = { ACAO_TOMADA: 'AcaoTomada', PROTOCOLO: 'Protocolo', TIPO_TRAFEGO: 'TipoTrafego', SEGMENTO_REDE: null };

  // ------------------------------------------------------------------ estado

  const estado = {
    token: sessionStorage.getItem('token'),
    usuario: null,
    perfis: [],
    idioma: localStorage.getItem('idioma') || ((navigator.language || '').toLowerCase().startsWith('en') ? 'en' : 'pt-BR'),
    textos: {},
    filtro: {},
    versaoFiltro: 0,
    carregado: {},          // vista → versão do filtro já carregada
    requisicao: {},         // vista → número da última requisição (descarta respostas atrasadas)
    painel: null,           // dados do painel
    modoTabela: { mensal: false, severidade: false },
    focoMensal: null,
    pagina: 0,
    tamanho: 20,
    ordem: 'dataHora,desc',
    totalPaginas: 0,
    relatorios: [],
    timerRelatorios: null,
  };

  const $ = (sel, raiz = document) => raiz.querySelector(sel);
  const $$ = (sel, raiz = document) => [...raiz.querySelectorAll(sel)];

  // ------------------------------------------------------------------ utilidades

  /** Texto traduzido; {0}, {1}... são substituídos pelos argumentos. */
  function t(chave, ...args) {
    const texto = estado.textos[chave] ?? chave;
    return texto.replace(/\{(\d+)}/g, (_, i) => args[i] ?? '');
  }
  const rotulo = (tipoEnum, valor) => (valor == null ? '—' : t(`enum.${tipoEnum}.${valor}`));
  const ehAdmin = () => estado.perfis.includes('ADMIN');
  /** Nome amigável de um campo da API (ex.: tipoAtaque → "Tipo de ataque"). */
  const nomeCampo = campo => (estado.textos[`web.campo.${campo}`] ? t(`web.campo.${campo}`) : campo);

  /** Cria elementos sem innerHTML (os dados do CSV nunca são interpretados como HTML). */
  function el(tag, attrs = {}, ...filhos) {
    const e = document.createElement(tag);
    for (const [k, v] of Object.entries(attrs)) {
      if (v == null || v === false) continue;
      if (k === 'class') e.className = v;
      else if (k.startsWith('on')) e.addEventListener(k.slice(2), v);
      else if (k in e && typeof v !== 'string') e[k] = v;
      else e.setAttribute(k, v === true ? '' : v);
    }
    for (const f of filhos.flat()) if (f != null && f !== false) e.append(f instanceof Node ? f : String(f));
    return e;
  }

  /** Mesmo que el(), para elementos SVG. */
  function svg(tag, attrs = {}, ...filhos) {
    const e = document.createElementNS('http://www.w3.org/2000/svg', tag);
    for (const [k, v] of Object.entries(attrs)) if (v != null) e.setAttribute(k, v);
    for (const f of filhos.flat()) if (f != null) e.append(f instanceof Node ? f : String(f));
    return e;
  }

  const formatoNumero = () => new Intl.NumberFormat(estado.idioma);
  const formatoDecimal = () => new Intl.NumberFormat(estado.idioma, { minimumFractionDigits: 1, maximumFractionDigits: 1 });
  /** 0.3372 → "33,7%" */
  const porcento = (fracao, casas = 1) =>
    new Intl.NumberFormat(estado.idioma, { style: 'percent', maximumFractionDigits: casas, minimumFractionDigits: casas }).format(fracao || 0);
  function formatarData(iso) {
    if (!iso) return '—';
    return new Intl.DateTimeFormat(estado.idioma, { dateStyle: 'short', timeStyle: 'medium' }).format(new Date(iso));
  }
  const formatarDia = iso => new Intl.DateTimeFormat(estado.idioma, { dateStyle: 'short' }).format(new Date(iso));
  /** "2023-01" → "janeiro de 2023" (formato: long) ou "jan." (formato: short, sem ano). */
  function nomeMes(chave, formato = 'long', comAno = true) {
    const [a, m] = chave.split('-').map(Number);
    return new Intl.DateTimeFormat(estado.idioma, { month: formato, year: comAno ? 'numeric' : undefined }).format(new Date(a, m - 1, 1));
  }

  function aviso(titulo, detalhe, erros = [], tipo = 'ok') {
    const caixa = el('div', { class: `aviso ${tipo === 'erro' ? 'aviso--erro' : ''}`, role: tipo === 'erro' ? 'alert' : 'status' },
      el('strong', {}, titulo), detalhe ? el('span', {}, detalhe) : null,
      erros.length ? el('ul', {}, erros.map(e => el('li', {}, e.campo ? `${nomeCampo(e.campo)}: ${e.mensagem}` : e.mensagem))) : null);
    $('#avisos').append(caixa);
    setTimeout(() => caixa.remove(), tipo === 'erro' ? 8000 : 4000);
  }

  class ErroApi extends Error {
    constructor(problema) {
      super(problema.detail || problema.title);
      this.problema = problema;
    }
  }

  function avisarErro(e) {
    if (e instanceof ErroApi) aviso(e.problema.title, e.problema.detail, e.problema.erros || [], 'erro');
    else aviso(t('web.erro.conexao'), e.message, [], 'erro');
  }

  // ------------------------------------------------------------------ chamadas à API

  async function api(caminho, { metodo = 'GET', corpo, token = estado.token, bruto = false } = {}) {
    const headers = { 'Accept-Language': estado.idioma };
    if (token) headers.Authorization = `Bearer ${token}`;
    if (corpo !== undefined) headers['Content-Type'] = 'application/json';
    const resp = await fetch(caminho, { method: metodo, headers, body: corpo !== undefined ? JSON.stringify(corpo) : undefined });
    if (!resp.ok) {
      let problema;
      try { problema = await resp.json(); } catch { problema = { title: `HTTP ${resp.status}`, status: resp.status }; }
      // token expirado durante o uso: volta para o login avisando
      if (resp.status === 401 && token && token === estado.token && estado.usuario) sair(t('web.login.expirada'));
      throw new ErroApi(problema);
    }
    if (bruto) return resp;
    return resp.status === 204 ? null : resp.json();
  }

  /** Converte o objeto de filtro em query string (listas viram parâmetros repetidos). */
  function queryDoFiltro(filtro, extras = {}) {
    const p = new URLSearchParams();
    for (const [k, v] of Object.entries({ ...filtro, ...extras })) {
      if (Array.isArray(v)) v.forEach(x => p.append(k, x));
      else if (v !== '' && v != null) p.append(k, v);
    }
    return p.toString();
  }

  /** Marca o início de uma requisição da vista; a resposta só é usada se ainda for a mais recente. */
  function novaRequisicao(vista) {
    const n = (estado.requisicao[vista] || 0) + 1;
    estado.requisicao[vista] = n;
    return () => estado.requisicao[vista] === n;
  }

  // ------------------------------------------------------------------ idioma

  async function carregarIdioma() {
    const r = await api(`/api/i18n?lang=${encodeURIComponent(estado.idioma)}`, { token: null });
    estado.textos = r.mensagens;
    document.documentElement.lang = r.idioma;
    document.title = t('web.titulo');
    $$('[data-i18n]').forEach(e => { e.textContent = t(e.dataset.i18n); });
    $$('[data-i18n-placeholder]').forEach(e => { e.placeholder = t(e.dataset.i18nPlaceholder); });
    $$('[data-i18n-aria]').forEach(e => { e.setAttribute('aria-label', t(e.dataset.i18nAria)); });
    $$('[data-alternar]').forEach(b => {
      b.textContent = t(estado.modoTabela[b.dataset.alternar] ? 'web.painel.verGrafico' : 'web.painel.verTabela');
    });
    montarOpcoesFiltro();
    montarCabecalho();
    atualizarResumoFiltros();
    if (estado.usuario) mostrarUsuario();
  }

  function montarOpcoesFiltro() {
    $$('.opcoes[data-enum]').forEach(caixa => {
      const marcados = new Set($$('input:checked', caixa).map(i => i.value));
      caixa.replaceChildren(...ENUMS[caixa.dataset.enum].map(v =>
        el('label', {}, el('input', { type: 'checkbox', name: caixa.dataset.campo, value: v, checked: marcados.has(v) }),
          rotulo(caixa.dataset.enum, v))));
    });
    $$('select[data-enum-select]').forEach(sel => {
      const atual = sel.value || ENUMS[sel.dataset.enumSelect][0];
      sel.replaceChildren(...ENUMS[sel.dataset.enumSelect].map(v =>
        el('option', { value: v, selected: v === atual }, rotulo(sel.dataset.enumSelect, v))));
    });
  }

  // ------------------------------------------------------------------ login

  /** Troca usuário e senha por um token JWT. */
  async function login(usuario, senha) {
    const r = await api('/api/auth/login', { metodo: 'POST', corpo: { usuario, senha }, token: null });
    return r.token;
  }

  /** Valida o token (GET /api/eu) e abre a aplicação. */
  async function entrar(token) {
    const eu = await api('/api/eu', { token });
    estado.token = token;
    estado.usuario = eu.usuario;
    estado.perfis = eu.perfis;
    sessionStorage.setItem('token', token);
    mostrarUsuario();
    $('#tela-login').hidden = true;
    $('#tela-app').hidden = false;
    $('#abas').hidden = false;
    estado.carregado = {};
    await mostrarVista();
  }

  /** JWT é stateless: sair = descartar o token no navegador. */
  function sair(motivo) {
    sessionStorage.removeItem('token');
    Object.assign(estado, { token: null, usuario: null, perfis: [], painel: null, carregado: {} });
    clearTimeout(estado.timerRelatorios);
    esconderBalao();
    $('#usuario').hidden = true;
    $('#abas').hidden = true;
    $('#tela-app').hidden = true;
    $('#tela-login').hidden = false;
    const erro = $('#login-erro');
    erro.textContent = typeof motivo === 'string' ? motivo : '';
    erro.hidden = typeof motivo !== 'string';
  }

  function mostrarUsuario() {
    $('#usuario').hidden = false;
    $('#usuario-nome').textContent = estado.usuario;
    $('#usuario-inicial').textContent = (estado.usuario || '?').slice(0, 1);
    $('#usuario-perfil').textContent = t(`web.perfil.${ehAdmin() ? 'ADMIN' : 'ANALISTA'}`);
    $$('[data-admin]').forEach(e => { e.hidden = !ehAdmin(); });
  }

  // ------------------------------------------------------------------ abas

  const vistaAtual = () => (VISTAS.includes(location.hash.slice(1)) ? location.hash.slice(1) : 'painel');

  function mostrarVista() {
    const vista = vistaAtual();
    esconderBalao();
    $$('.vista').forEach(s => { s.hidden = s.dataset.vista !== vista; });
    $$('#abas a').forEach(a => {
      if (a.dataset.aba === vista) a.setAttribute('aria-current', 'page');
      else a.removeAttribute('aria-current');
    });
    return carregarVista(vista);
  }

  /** Carrega a vista só se os filtros mudaram desde a última vez (relatórios: sempre). */
  function carregarVista(vista) {
    if (!estado.usuario) return Promise.resolve();
    if (vista !== 'relatorios' && estado.carregado[vista] === estado.versaoFiltro) return Promise.resolve();
    estado.carregado[vista] = estado.versaoFiltro;
    if (vista === 'painel') return carregarPainel();
    if (vista === 'ataques') return carregarTabela();
    return carregarRelatorios();
  }

  /** Filtros mudaram (ou um ataque foi alterado): recarrega a vista visível; as outras, quando abertas. */
  function recarregar() {
    estado.versaoFiltro += 1;
    return carregarVista(vistaAtual());
  }

  function mostrarTotal(total) {
    $('#total-filtrado').textContent = t('web.filtros.resultado', formatoNumero().format(total));
  }

  // ------------------------------------------------------------------ barra de filtros

  function lerFiltros() {
    const form = $('#form-filtros');
    const dados = new FormData(form);
    const filtro = {};
    for (const caixa of $$('.opcoes[data-campo]', form)) {
      const valores = dados.getAll(caixa.dataset.campo);
      if (valores.length) filtro[caixa.dataset.campo] = valores;
    }
    for (const nome of ['dataInicio', 'dataFim', 'pontuacaoMin', 'pontuacaoMax', 'ipOrigem', 'texto']) {
      const v = (dados.get(nome) || '').trim();
      if (v) filtro[nome] = v;
    }
    if (dados.get('situacao') && dados.get('situacao') !== 'ATIVOS') filtro.situacao = dados.get('situacao');
    return filtro;
  }

  function aplicarFiltros() {
    const novo = lerFiltros();
    if (JSON.stringify(novo) === JSON.stringify(estado.filtro)) return;
    estado.filtro = novo;
    estado.pagina = 0;
    atualizarResumoFiltros();
    recarregar();
  }

  /** Mostra no botão de cada filtro o que está selecionado (ex.: "Severidade | Alta"). */
  function atualizarResumoFiltros() {
    const f = estado.filtro;
    for (const d of $$('#form-filtros details.filtro')) {
      let resumo = '';
      if (d.dataset.resumo === 'opcoes') {
        const caixa = $('.opcoes', d);
        const nomes = (f[caixa.dataset.campo] || []).map(v => rotulo(caixa.dataset.enum, v));
        resumo = nomes.length > 2 ? t('web.filtros.selecionados', nomes.length) : nomes.join(', ');
      } else if (d.dataset.resumo === 'periodo' && (f.dataInicio || f.dataFim)) {
        resumo = `${f.dataInicio ? formatarDia(f.dataInicio) : '…'} – ${f.dataFim ? formatarDia(f.dataFim) : '…'}`;
      } else if (d.dataset.resumo === 'pontuacao' && (f.pontuacaoMin || f.pontuacaoMax)) {
        resumo = `${f.pontuacaoMin || 0} – ${f.pontuacaoMax || 100}`;
      } else if (d.dataset.resumo === 'mais') {
        const valores = [f.ipOrigem, f.texto, f.situacao && rotulo('Situacao', f.situacao)].filter(Boolean);
        resumo = valores.length > 1 ? t('web.filtros.selecionados', valores.length) : (valores[0] || '');
      }
      $('.filtro__valor', d).textContent = resumo;
      d.classList.toggle('filtro--ativo', Boolean(resumo));
    }
    $('#limpar-filtros').hidden = Object.keys(f).length === 0;
  }

  const fecharFiltros = (exceto = null) => $$('#form-filtros details[open]').forEach(d => { if (d !== exceto) d.open = false; });

  // ------------------------------------------------------------------ balão (tooltip) dos gráficos

  const balao = $('#balao');

  /** linhas: [cor da chave | null, valor em destaque, rótulo] */
  function mostrarBalao(titulo, linhas, x, y) {
    balao.replaceChildren(el('div', { class: 'balao__titulo' }, titulo),
      ...linhas.map(([cor, valor, texto]) => el('div', { class: 'balao__linha' },
        cor ? el('i', { class: 'balao__chave', style: `background:${cor}` }) : null,
        el('strong', {}, valor), el('span', {}, texto))));
    balao.hidden = false;
    const r = balao.getBoundingClientRect();
    let esquerda = x + 14;
    let topo = y - r.height - 12;
    if (esquerda + r.width > innerWidth - 8) esquerda = x - r.width - 14;
    if (topo < 8) topo = y + 18;
    balao.style.left = `${Math.max(8, esquerda)}px`;
    balao.style.top = `${topo}px`;
  }
  function esconderBalao() { balao.hidden = true; }

  /** Liga o balão a um elemento: segue o ponteiro e também aparece no foco pelo teclado. */
  function comBalao(elemento, conteudo) {
    elemento.addEventListener('pointermove', ev => { const [ti, li] = conteudo(); mostrarBalao(ti, li, ev.clientX, ev.clientY); });
    elemento.addEventListener('pointerleave', esconderBalao);
    elemento.addEventListener('focus', () => {
      const r = elemento.getBoundingClientRect();
      const [ti, li] = conteudo();
      mostrarBalao(ti, li, r.left + r.width / 2, r.top);
    });
    elemento.addEventListener('blur', esconderBalao);
  }

  // ------------------------------------------------------------------ painel

  async function carregarPainel() {
    const atual = novaRequisicao('painel');
    const vista = $('#vista-painel');
    vista.classList.add('vista--carregando');   // mantém o gráfico anterior, esmaecido, até chegar o novo
    const q = queryDoFiltro(estado.filtro);
    try {
      const [tipos, meses, ...grupos] = await Promise.all([
        api(`/api/estatisticas/tipos-ataque?${q}`),
        api(`/api/estatisticas/por-mes?${q}`),
        ...Object.keys(DIMENSOES).map(d => api(`/api/estatisticas?${queryDoFiltro(estado.filtro, { agruparPor: d })}`)),
      ]);
      if (!atual()) return;
      estado.painel = { tipos, meses: preencherMeses(meses), grupos: Object.fromEntries(Object.keys(DIMENSOES).map((d, i) => [d, grupos[i]])) };
      renderizarPainel();
    } catch (e) {
      if (atual()) avisarErro(e);
    } finally {
      if (atual()) vista.classList.remove('vista--carregando');
    }
  }

  function renderizarPainel() {
    if (!estado.painel) return;
    const total = estado.painel.tipos.reduce((s, d) => s + d.total, 0);
    mostrarTotal(total);
    desenharKpis();
    desenharMensal();
    desenharSeveridade();
    desenharDistribuicoes();
  }

  function desenharKpis() {
    const tipos = estado.painel.tipos;
    const nf = formatoNumero();
    const soma = campo => tipos.reduce((s, d) => s + (d[campo] || 0), 0);
    const total = soma('total');
    const alta = soma('severidadeAlta');
    const bloqueados = soma('bloqueados');
    const media = total ? tipos.reduce((s, d) => s + (d.pontuacaoMedia || 0) * d.total, 0) / total : null;

    const kpi = (rotuloKpi, valor, sub, fracao) => el('article', { class: 'cartao kpi' },
      el('span', { class: 'kpi__rotulo' }, rotuloKpi),
      el('span', { class: 'kpi__valor' }, valor),
      el('span', { class: 'kpi__sub' }, sub),
      fracao == null ? null : el('div', { class: 'medidor', 'aria-hidden': 'true' },
        el('span', { style: `width:${Math.min(100, fracao * 100).toFixed(2)}%` })));

    $('#kpis').replaceChildren(
      kpi(t('web.painel.total'), nf.format(total), t('web.painel.totalDica')),
      kpi(t('web.painel.alta'), nf.format(alta), t('web.painel.doTotal', porcento(total ? alta / total : 0)), total ? alta / total : 0),
      kpi(t('web.painel.bloqueados'), nf.format(bloqueados), t('web.painel.doTotal', porcento(total ? bloqueados / total : 0)), total ? bloqueados / total : 0),
      kpi(t('web.painel.pontuacao'), media == null ? '—' : formatoDecimal().format(media), t('web.painel.pontuacaoDica'), media == null ? null : media / 100));
  }

  /** A API só devolve meses com ataques; o gráfico precisa dos meses vazios como zero. */
  function preencherMeses(meses) {
    if (!meses.length) return [];
    const porChave = new Map(meses.map(m => [m.mes, m]));
    let [a, m] = meses[0].mes.split('-').map(Number);
    const [aFim, mFim] = meses.at(-1).mes.split('-').map(Number);
    const resultado = [];
    while (a < aFim || (a === aFim && m <= mFim)) {
      const chave = `${a}-${String(m).padStart(2, '0')}`;
      resultado.push(porChave.get(chave) || { mes: chave, total: 0, severidadeAlta: 0 });
      m += 1;
      if (m > 12) { m = 1; a += 1; }
    }
    return resultado;
  }

  /** Marcas "redondas" para o eixo Y: 0, 250, 500, 750, 1000... */
  function marcasEixo(maximo, alvo = 4) {
    if (maximo <= 0) return [0, 1];
    const bruto = maximo / alvo;
    const potencia = 10 ** Math.floor(Math.log10(bruto));
    const passo = Math.max(1, [1, 2, 2.5, 5, 10].map(f => f * potencia).find(p => p >= bruto));
    return Array.from({ length: Math.ceil(maximo / passo) + 1 }, (_, i) => i * passo);
  }
  const textoEixo = v => (v >= 10000
    ? new Intl.NumberFormat(estado.idioma, { notation: 'compact' }).format(v)
    : formatoNumero().format(v));

  /** Rótulos do eixo X: meses (período curto) ou anos, sem encavalar. */
  function rotulosX(pontos, larguraUtil) {
    const n = pontos.length;
    const mes = i => Number(pontos[i].mes.slice(5));
    if (n <= 14) {
      const pulo = larguraUtil / n < 38 ? 2 : 1;
      return pontos.map((p, i) => [i, nomeMes(p.mes, 'short', false)]).filter(([i]) => i % pulo === 0);
    }
    const janeiros = pontos.map((p, i) => i).filter(i => mes(i) === 1);
    const rotulos = janeiros.map(i => [i, pontos[i].mes.slice(0, 4)]);
    if (!janeiros.length || janeiros[0] >= 4) rotulos.unshift([0, pontos[0].mes.slice(0, 4)]);
    return rotulos;
  }

  function desenharMensal() {
    const caixa = $('#grafico-mensal');
    const pontos = estado.painel?.meses || [];
    const nf = formatoNumero();
    if (!pontos.length) {
      caixa.replaceChildren(el('p', { class: 'grafico__vazio' }, t('web.painel.vazio')));
      return;
    }
    if (estado.modoTabela.mensal) {
      caixa.replaceChildren(el('div', { class: 'tabela-limitada' }, el('table', { class: 'tabela tabela--grafico' },
        el('thead', {}, el('tr', {}, el('th', {}, t('web.painel.mes')), el('th', { class: 'num' }, t('web.painel.total')),
          el('th', { class: 'num' }, t('web.painel.alta')))),
        el('tbody', {}, pontos.map(p => el('tr', {}, el('td', {}, nomeMes(p.mes)),
          el('td', { class: 'num' }, nf.format(p.total)), el('td', { class: 'num' }, nf.format(p.severidadeAlta))))))));
      return;
    }

    const largura = Math.max(280, caixa.clientWidth);
    const altura = 260;
    const m = { topo: 12, dir: 14, base: 28, esq: 44 };
    const w = largura - m.esq - m.dir;
    const h = altura - m.topo - m.base;
    const marcas = marcasEixo(Math.max(...pontos.map(p => p.total)));
    const teto = marcas.at(-1);
    const n = pontos.length;
    const x = i => m.esq + (n === 1 ? w / 2 : (i * w) / (n - 1));
    const ultimoDia = mesParcial(pontos[n - 1]);   // data do último registro, se o mês terminar antes do fim
    const y = v => m.topo + h - (v / teto) * h;

    const grafico = svg('svg', {
      width: largura, height: altura, viewBox: `0 0 ${largura} ${altura}`, class: 'alvo-grafico', tabindex: 0,
      role: 'img', 'aria-label': `${t('web.painel.mensal.titulo')}: ${nomeMes(pontos[0].mes)} – ${nomeMes(pontos.at(-1).mes)}`,
    });
    for (const v of marcas) {
      grafico.append(
        svg('line', { x1: m.esq, x2: largura - m.dir, y1: y(v), y2: y(v), stroke: v === 0 ? 'var(--eixo)' : 'var(--grade)', 'shape-rendering': 'crispEdges' }),
        svg('text', { x: m.esq - 8, y: y(v) + 4, 'text-anchor': 'end' }, textoEixo(v)));
    }
    for (const [i, texto] of rotulosX(pontos, w)) {
      grafico.append(svg('text', { x: x(i), y: altura - 8, 'text-anchor': i === 0 && n > 14 ? 'start' : 'middle' }, texto));
    }
    const caminho = pontos.map((p, i) => `${i ? 'L' : 'M'}${x(i).toFixed(1)},${y(p.total).toFixed(1)}`).join('');
    // mês incompleto: o último trecho fica tracejado, para a queda não parecer uma redução real
    const cheio = ultimoDia && n > 1 ? pontos.slice(0, -1) : pontos;
    const caminhoCheio = cheio.map((p, i) => `${i ? 'L' : 'M'}${x(i).toFixed(1)},${y(p.total).toFixed(1)}`).join('');
    const linha = { fill: 'none', stroke: 'var(--serie)', 'stroke-width': 2, 'stroke-linejoin': 'round', 'stroke-linecap': 'round' };
    grafico.append(
      svg('path', { d: `${caminho}L${x(n - 1).toFixed(1)},${y(0)}L${x(0).toFixed(1)},${y(0)}Z`, fill: 'var(--serie-area)' }),
      svg('path', { d: caminhoCheio, ...linha }),
      ultimoDia && n > 1 ? svg('path', { d: `M${x(n - 2).toFixed(1)},${y(pontos[n - 2].total).toFixed(1)}L${x(n - 1).toFixed(1)},${y(pontos[n - 1].total).toFixed(1)}`, ...linha, 'stroke-dasharray': '4 4' }) : null,
      svg('circle', { cx: x(n - 1), cy: y(pontos[n - 1].total), r: 4, fill: ultimoDia ? 'var(--superficie)' : 'var(--serie)', stroke: ultimoDia ? 'var(--serie)' : 'var(--superficie)', 'stroke-width': 2 }));

    // mira (crosshair): linha vertical que gruda no mês mais próximo do ponteiro
    const mira = svg('line', { y1: m.topo, y2: m.topo + h, stroke: '#4a4a4a', 'shape-rendering': 'crispEdges', visibility: 'hidden' });
    const marcador = svg('circle', { r: 4.5, fill: 'var(--serie)', stroke: 'var(--superficie)', 'stroke-width': 2, visibility: 'hidden' });
    grafico.append(mira, marcador);

    const destacar = (i, cx, cy) => {
      estado.focoMensal = i;
      const p = pontos[i];
      mira.setAttribute('x1', x(i)); mira.setAttribute('x2', x(i)); mira.setAttribute('visibility', 'visible');
      marcador.setAttribute('cx', x(i)); marcador.setAttribute('cy', y(p.total)); marcador.setAttribute('visibility', 'visible');
      mostrarBalao(i === n - 1 && ultimoDia ? `${nomeMes(p.mes)} · ${t('web.painel.mensal.ate', formatarDia(ultimoDia))}` : nomeMes(p.mes), [
        ['var(--serie)', nf.format(p.total), t('web.painel.ataques')],
        [null, nf.format(p.severidadeAlta), `${t('web.painel.alta')} (${porcento(p.total ? p.severidadeAlta / p.total : 0)})`],
      ], cx, cy);
    };
    const apagar = () => { mira.setAttribute('visibility', 'hidden'); marcador.setAttribute('visibility', 'hidden'); esconderBalao(); };
    const indice = px => Math.min(n - 1, Math.max(0, Math.round(n === 1 ? 0 : ((px - m.esq) / w) * (n - 1))));
    const pontoNaTela = i => { const r = grafico.getBoundingClientRect(); return [r.left + x(i), r.top + y(pontos[i].total)]; };

    grafico.addEventListener('pointermove', ev => {
      const r = grafico.getBoundingClientRect();
      destacar(indice(ev.clientX - r.left), ev.clientX, ev.clientY);
    });
    grafico.addEventListener('pointerleave', apagar);
    grafico.addEventListener('focus', () => { const i = estado.focoMensal ?? n - 1; destacar(Math.min(i, n - 1), ...pontoNaTela(Math.min(i, n - 1))); });
    grafico.addEventListener('blur', apagar);
    grafico.addEventListener('keydown', ev => {
      const passos = { ArrowLeft: -1, ArrowRight: 1, Home: -n, End: n };
      if (!(ev.key in passos)) return;
      ev.preventDefault();
      const i = Math.min(n - 1, Math.max(0, (estado.focoMensal ?? n - 1) + passos[ev.key]));
      destacar(i, ...pontoNaTela(i));
    });
    caixa.replaceChildren(grafico, ultimoDia ? el('p', { class: 'nota-grafico' },
      el('span', { class: 'nota-grafico__tracejado', 'aria-hidden': 'true' }), t('web.painel.mensal.parcial', formatarDia(ultimoDia))) : null);
  }

  /** Data do último registro do mês, se ele parar antes do último dia (ex.: o dataset termina em 11/10/2023). */
  function mesParcial(ponto) {
    if (!ponto?.ultimoRegistro) return null;
    const [a, m] = ponto.mes.split('-').map(Number);
    const ultimo = new Date(ponto.ultimoRegistro);
    return ultimo.getDate() < new Date(a, m, 0).getDate() ? ponto.ultimoRegistro : null;
  }

  function desenharSeveridade() {
    const caixa = $('#grafico-severidade');
    const tipos = [...estado.painel.tipos].sort((a, b) => b.total - a.total);
    const nf = formatoNumero();
    const legenda = $('#legenda-severidade');
    legenda.replaceChildren(...SEVERIDADES.map(([sev]) => el('span', { class: 'legenda__item' },
      el('span', { class: 'amostra', style: `background:var(--sev-${sev})` }), rotulo('NivelSeveridade', sev))));
    legenda.hidden = estado.modoTabela.severidade || !tipos.length;

    if (!tipos.length) {
      caixa.replaceChildren(el('p', { class: 'grafico__vazio' }, t('web.painel.vazio')));
      return;
    }
    if (estado.modoTabela.severidade) {
      caixa.replaceChildren(el('div', { class: 'tabela-rolagem' }, el('table', { class: 'tabela tabela--grafico' },
        el('thead', {}, el('tr', {}, el('th', {}, t('web.painel.tipo')),
          SEVERIDADES.map(([sev]) => el('th', { class: 'num' }, rotulo('NivelSeveridade', sev))),
          el('th', { class: 'num' }, t('web.painel.total')))),
        el('tbody', {}, tipos.map(d => el('tr', {}, el('td', {}, rotulo('TipoAtaque', d.tipoAtaque)),
          SEVERIDADES.map(([, campo]) => el('td', { class: 'num' }, `${nf.format(d[campo])} (${porcento(d[campo] / d.total)})`)),
          el('td', { class: 'num' }, nf.format(d.total))))))));
      return;
    }

    caixa.replaceChildren(el('div', { class: 'segmentos-lista' }, tipos.map(d => {
      const nome = rotulo('TipoAtaque', d.tipoAtaque);
      const descricao = SEVERIDADES.map(([sev, campo]) =>
        `${rotulo('NivelSeveridade', sev)} ${nf.format(d[campo])} (${porcento(d[campo] / d.total)})`).join(', ');
      return el('div', {},
        el('div', { class: 'segmentos__topo' },
          el('span', { class: 'segmentos__nome' }, nome),
          el('span', { class: 'segmentos__meta' }, `${t('web.painel.ataquesTotal', nf.format(d.total))} · ${porcento(d.percentual / 100)}`)),
        el('div', { class: 'segmentos', role: 'img', 'aria-label': `${nome}: ${descricao}` },
          SEVERIDADES.filter(([, campo]) => d[campo] > 0).map(([sev, campo]) => {
            const segmento = el('div', { class: `segmento segmento--${sev}`, style: `flex:${d[campo]} 1 0`, tabindex: 0 },
              el('span', {}, porcento(d[campo] / d.total, 0)));
            comBalao(segmento, () => [nome, [[`var(--sev-${sev})`, nf.format(d[campo]), `${rotulo('NivelSeveridade', sev)} · ${porcento(d[campo] / d.total)}`]]]);
            return segmento;
          })));
    })));
    ajustarRotulosSegmentos();
  }

  /** Um rótulo que não cabe no segmento não é cortado: some (o valor continua no balão e na tabela). */
  function ajustarRotulosSegmentos() {
    for (const segmento of $$('#grafico-severidade .segmento')) {
      const rotuloSeg = segmento.firstElementChild;
      rotuloSeg.hidden = false;
      if (rotuloSeg.offsetWidth + 16 > segmento.clientWidth) rotuloSeg.hidden = true;
    }
  }

  function nomeValor(dimensao, valor) {
    const tipoEnum = DIMENSOES[dimensao];
    if (tipoEnum) return rotulo(tipoEnum, valor);
    const segmento = /^Segment (\S+)$/.exec(valor || '');
    return segmento ? t('web.painel.segmentoNome', segmento[1]) : (valor ?? '—');
  }

  function desenharDistribuicoes() {
    const nf = formatoNumero();
    for (const cartao of $$('[data-dimensao]')) {
      const dimensao = cartao.dataset.dimensao;
      const grupos = estado.painel.grupos[dimensao] || [];
      const caixa = $('.grafico__corpo', cartao);
      if (!grupos.length) {
        caixa.replaceChildren(el('p', { class: 'grafico__vazio' }, t('web.painel.vazio')));
        continue;
      }
      const maior = Math.max(...grupos.map(g => g.total));
      caixa.replaceChildren(el('div', { class: 'barras' }, grupos.map(g => el('div', { class: 'barras__linha' },
        el('div', { class: 'barras__topo' },
          el('span', {}, nomeValor(dimensao, g.valor)),
          el('span', { class: 'barras__valor' }, el('strong', {}, nf.format(g.total)), ` · ${porcento(g.percentual / 100)}`)),
        el('div', { class: 'barras__trilho', 'aria-hidden': 'true' },
          el('div', { class: 'barras__barra', style: `width:${((g.total / maior) * 100).toFixed(2)}%` }))))));
    }
  }

  // ------------------------------------------------------------------ tabela

  function montarCabecalho() {
    const [campoOrdem, direcao] = estado.ordem.split(',');
    $('#cabecalho-tabela').replaceChildren(...COLUNAS.map(([campo, tipo]) =>
      el('th', { 'data-ordem': campo, class: tipo === 'num' || tipo === 'id' ? 'num' : null, scope: 'col', 'aria-sort': campo === campoOrdem ? (direcao === 'asc' ? 'ascending' : 'descending') : null },
        t(estado.textos[`web.coluna.${campo}`] ? `web.coluna.${campo}` : `web.campo.${campo}`), campo === campoOrdem ? el('span', { class: 'seta' }, direcao === 'asc' ? '▲' : '▼') : null)));
  }

  /** Ícone de sinal: 1, 2 ou 3 barras preenchidas (a cor nunca é o único indicador). */
  const iconeSeveridade = () => svg('svg', { viewBox: '0 0 13 12', 'aria-hidden': 'true' },
    svg('rect', { x: 0, y: 7, width: 3, height: 5, rx: 1 }),
    svg('rect', { x: 5, y: 4, width: 3, height: 8, rx: 1 }),
    svg('rect', { x: 10, y: 0, width: 3, height: 12, rx: 1 }));

  function celula(ataque, campo, tipo = '') {
    const v = ataque[campo];
    if (tipo === 'id') return el('td', { class: 'num' }, v ?? '—');
    if (tipo === 'num') return el('td', { class: 'num' }, v == null ? '—' : formatoNumero().format(v));
    if (tipo === 'data') return el('td', {}, formatarData(v));
    if (tipo === 'ip') return el('td', { class: 'mono' }, v ?? '—');
    if (tipo === 'sev') return el('td', {}, el('span', { class: `sev sev--${v}` }, iconeSeveridade(), rotulo('NivelSeveridade', v)));
    if (tipo.startsWith('enum:')) return el('td', {}, rotulo(tipo.slice(5), v));
    return el('td', {}, v ?? '—');
  }

  async function carregarTabela() {
    const atual = novaRequisicao('ataques');
    const corpo = $('#corpo-tabela');
    if (!corpo.children.length) {
      corpo.replaceChildren(el('tr', {}, el('td', { class: 'vazio', colSpan: COLUNAS.length }, t('web.tabela.carregando'))));
    }
    try {
      const q = queryDoFiltro(estado.filtro, { page: estado.pagina, size: estado.tamanho, sort: estado.ordem });
      const pagina = await api(`/api/ataques?${q}`);
      if (!atual()) return;
      estado.totalPaginas = pagina.totalPaginas;
      if (!pagina.conteudo.length) {
        corpo.replaceChildren(el('tr', {}, el('td', { class: 'vazio', colSpan: COLUNAS.length }, t('web.tabela.vazio'))));
      } else {
        corpo.replaceChildren(...pagina.conteudo.map(a =>
          el('tr', { 'data-id': a.id, class: a.excluidoEm ? 'excluido' : null, tabindex: 0,
                     onclick: () => abrirDetalhes(a.id, a), onkeydown: ev => { if (ev.key === 'Enter') abrirDetalhes(a.id, a); } },
            COLUNAS.map(([campo, tipo]) => celula(a, campo, tipo)))));
      }
      const nf = formatoNumero();
      mostrarTotal(pagina.totalElementos);
      $('#info-paginacao').textContent = t('web.paginacao.info', nf.format(pagina.totalPaginas ? pagina.pagina + 1 : 0),
        nf.format(pagina.totalPaginas), nf.format(pagina.totalElementos));
      $('#anterior').disabled = pagina.pagina <= 0;
      $('#proxima').disabled = pagina.pagina + 1 >= pagina.totalPaginas;
    } catch (e) {
      if (!atual()) return;
      corpo.replaceChildren();
      avisarErro(e);
    }
  }

  // ------------------------------------------------------------------ diálogo: detalhes / formulário

  const dialogo = $('#dialogo');
  function abrirDialogo(titulo, ...conteudo) {
    $('#dialogo-titulo').textContent = titulo;
    $('#dialogo-corpo').replaceChildren(...conteudo.filter(c => c != null));
    if (!dialogo.open) dialogo.showModal();
  }
  const fecharDialogo = () => dialogo.close();

  function valorExibicao(campo, v) {
    if (v == null || v === '') return '—';
    if (campo === 'dataHora' || campo === 'excluidoEm') return formatarData(v);
    if (ENUM_DO_CAMPO[campo]) return rotulo(ENUM_DO_CAMPO[campo], v);
    if (campo === 'pontuacaoAnomalia') return formatoNumero().format(v);
    if (typeof v === 'number') return String(v); // portas e tamanhos: sem separador de milhar
    return v;
  }

  async function abrirDetalhes(id, jaCarregado) {
    let ataque = jaCarregado;
    try {
      if (!ataque || !ataque.excluidoEm) ataque = await api(`/api/ataques/${id}`);
    } catch (e) { avisarErro(e); return; }

    const acoes = [];
    if (ehAdmin() && !ataque.excluidoEm) {
      acoes.push(el('button', { class: 'botao botao--perigo', onclick: () => excluir(ataque.id) }, t('web.acao.excluir')));
      acoes.push(el('button', { class: 'botao', onclick: () => abrirFormulario(ataque) }, t('web.acao.editar')));
    }
    if (ehAdmin() && ataque.excluidoEm) {
      acoes.push(el('button', { class: 'botao', onclick: () => restaurar(ataque.id) }, t('web.acao.restaurar')));
    }
    acoes.push(el('button', { class: 'botao botao--fantasma', onclick: fecharDialogo }, t('web.acao.fechar')));

    abrirDialogo(t('web.detalhe.titulo', ataque.id),
      ataque.excluidoEm ? el('p', { class: 'erro-texto' }, t('web.detalhe.excluido', formatarData(ataque.excluidoEm))) : null,
      el('dl', { class: 'detalhes' }, ORDEM_DETALHES.filter(c => c !== 'excluidoEm').flatMap(c =>
        [el('dt', {}, t(`web.campo.${c}`)), el('dd', {}, valorExibicao(c, ataque[c]))])),
      el('div', { class: 'rodape-dialogo' }, acoes));
  }

  function abrirFormulario(ataque) {
    const editando = Boolean(ataque);
    const form = el('form', { class: 'form-ataque', novalidate: true });
    for (const [nome, tipo, obrigatorio, extra = {}] of CAMPOS_FORM) {
      const valor = ataque?.[nome] ?? '';
      let campo;
      if (tipo.startsWith('enum:')) {
        const tipoEnum = tipo.slice(5);
        campo = el('select', { name: nome, required: obrigatorio },
          el('option', { value: '' }, '—'),
          ENUMS[tipoEnum].map(v => el('option', { value: v, selected: v === valor }, rotulo(tipoEnum, v))));
      } else if (tipo === 'textarea') {
        campo = el('textarea', { name: nome, rows: 3, maxLength: 1000 });
        campo.value = valor;
      } else {
        const tipoInput = { datetime: 'datetime-local', int: 'number', decimal: 'number' }[tipo] || 'text';
        campo = el('input', { name: nome, type: tipoInput, required: obrigatorio, value: valor,
          step: tipo === 'datetime' ? 1 : (extra.step ?? (tipo === 'int' ? 1 : null)), min: extra.min, max: extra.max });
      }
      form.append(el('label', { class: extra.largo ? 'largo' : null, 'data-campo': nome },
        el('span', {}, `${t(`web.campo.${nome}`)}${obrigatorio ? ' *' : ''}`), campo));
    }
    form.append(el('p', { class: 'discreto largo' }, t('web.form.obrigatorio')));
    form.append(el('div', { class: 'rodape-dialogo largo' },
      el('button', { class: 'botao botao--fantasma', type: 'button', onclick: fecharDialogo }, t('web.acao.cancelar')),
      el('button', { class: 'botao', type: 'submit' }, t('web.acao.salvar'))));

    form.addEventListener('submit', async ev => {
      ev.preventDefault();
      $$('.invalido', form).forEach(l => { l.classList.remove('invalido'); $('.msg-campo', l)?.remove(); });
      const corpo = {};
      for (const [nome, tipo] of CAMPOS_FORM) {
        const v = form.elements[nome].value.trim();
        if (v === '') corpo[nome] = null;
        else if (tipo === 'int') corpo[nome] = Number.parseInt(v, 10);
        else if (tipo === 'decimal') corpo[nome] = Number.parseFloat(v);
        else if (tipo === 'datetime') corpo[nome] = v.length === 16 ? `${v}:00` : v;
        else corpo[nome] = v;
      }
      try {
        const salvo = editando
          ? await api(`/api/ataques/${ataque.id}`, { metodo: 'PUT', corpo })
          : await api('/api/ataques', { metodo: 'POST', corpo });
        aviso(t(editando ? 'web.msg.atualizado' : 'web.msg.criado', salvo.id));
        fecharDialogo();
        recarregar();
      } catch (e) {
        // marca os campos que a API apontou como inválidos
        for (const erro of e.problema?.erros || []) {
          const label = $(`[data-campo="${CSS.escape(erro.campo)}"]`, form);
          if (label) { label.classList.add('invalido'); label.append(el('span', { class: 'msg-campo' }, erro.mensagem)); }
        }
        avisarErro(e);
      }
    });

    abrirDialogo(editando ? t('web.form.editar', ataque.id) : t('web.form.novo'), form);
  }

  async function excluir(id) {
    if (!confirm(t('web.confirmar.exclusao', id))) return;
    try {
      await api(`/api/ataques/${id}`, { metodo: 'DELETE' });
      aviso(t('web.msg.excluido', id));
      fecharDialogo();
      recarregar();
    } catch (e) { avisarErro(e); }
  }

  async function restaurar(id) {
    try {
      await api(`/api/ataques/${id}/restaurar`, { metodo: 'POST' });
      aviso(t('web.msg.restaurado', id));
      fecharDialogo();
      recarregar();
    } catch (e) { avisarErro(e); }
  }

  // ------------------------------------------------------------------ relatórios assíncronos

  async function solicitarRelatorio(tipo) {
    try {
      await api('/api/relatorios', { metodo: 'POST', corpo: { tipo, filtro: estado.filtro } });
      aviso(t('web.relatorios.solicitado'));
      carregarRelatorios();
    } catch (e) { avisarErro(e); }
  }

  async function carregarRelatorios() {
    clearTimeout(estado.timerRelatorios);
    try {
      estado.relatorios = await api('/api/relatorios');
    } catch (e) { avisarErro(e); return; }
    renderizarRelatorios();
    // enquanto houver relatório em andamento, consulta de novo (polling)
    if (estado.relatorios.some(r => r.status === 'PENDENTE' || r.status === 'PROCESSANDO')) {
      estado.timerRelatorios = setTimeout(carregarRelatorios, 1500);
    }
  }

  function renderizarRelatorios() {
    const corpo = $('#corpo-relatorios');
    if (!estado.relatorios.length) {
      corpo.replaceChildren(el('tr', {}, el('td', { class: 'vazio', colSpan: 5 }, t('web.relatorios.vazio'))));
      return;
    }
    corpo.replaceChildren(...estado.relatorios.map(r => el('tr', {},
      el('td', {}, rotulo('TipoRelatorio', r.tipo)),
      el('td', {}, el('span', { class: `status status--${r.status}`, title: r.mensagemErro || '' }, rotulo('StatusRelatorio', r.status))),
      el('td', {}, formatarData(r.criadoEm)),
      el('td', { class: 'num' }, r.status === 'CONCLUIDO' ? formatoNumero().format(r.registros) : '—'),
      el('td', {}, r.download ? el('button', { class: 'botao botao--fantasma', onclick: () => baixar(r) }, t('web.relatorios.baixar')) : null))));
  }

  /** O download precisa do cabeçalho Authorization (token), então é feito via fetch + Blob. */
  async function baixar(relatorio) {
    try {
      const resp = await api(relatorio.download, { bruto: true });
      const nome = /filename="?([^"]+)"?/.exec(resp.headers.get('Content-Disposition') || '')?.[1] || 'relatorio';
      const url = URL.createObjectURL(await resp.blob());
      el('a', { href: url, download: nome }).click();
      setTimeout(() => URL.revokeObjectURL(url), 1000);
    } catch (e) { avisarErro(e); }
  }

  // ------------------------------------------------------------------ eventos

  function ligarEventos() {
    $('#idioma').value = estado.idioma;
    $('#idioma').addEventListener('change', async ev => {
      estado.idioma = ev.target.value;
      localStorage.setItem('idioma', estado.idioma);
      await carregarIdioma();
      if (estado.usuario) {
        renderizarPainel();
        renderizarRelatorios();
        estado.carregado.ataques = null;   // a tabela tem textos traduzidos: recarrega quando for vista
        if (vistaAtual() === 'ataques') carregarVista('ataques');
      }
    });

    $('#form-login').addEventListener('submit', async ev => {
      ev.preventDefault();
      const dados = new FormData(ev.target);
      $('#login-erro').hidden = true;
      try {
        await entrar(await login(dados.get('usuario'), dados.get('senha')));
        ev.target.reset();
      } catch (e) {
        $('#login-erro').textContent = e instanceof ErroApi && e.problema.status === 401 ? t('web.login.erro') : e.message;
        $('#login-erro').hidden = false;
      }
    });
    $('#sair').addEventListener('click', () => sair());
    addEventListener('hashchange', () => { if (estado.usuario) mostrarVista(); });

    // filtros: aplicam sozinhos ao mudar; Enter num campo de texto aplica e fecha
    const form = $('#form-filtros');
    let espera;
    form.addEventListener('change', () => { clearTimeout(espera); espera = setTimeout(aplicarFiltros, 250); });
    form.addEventListener('submit', ev => { ev.preventDefault(); clearTimeout(espera); aplicarFiltros(); fecharFiltros(); });
    form.addEventListener('reset', () => setTimeout(() => {
      montarOpcoesFiltro();
      fecharFiltros();
      aplicarFiltros();
    }));
    $$('details.filtro', form).forEach(d => d.addEventListener('toggle', () => { if (d.open) fecharFiltros(d); }));
    document.addEventListener('click', ev => { if (!ev.target.closest('details.filtro')) fecharFiltros(); });
    document.addEventListener('keydown', ev => {
      if (ev.key !== 'Escape') return;
      const aberto = $('#form-filtros details[open]');
      if (aberto) { aberto.open = false; $('summary', aberto).focus(); }
    });

    // painel: alternar gráfico ↔ tabela (a tabela é a versão acessível de cada gráfico)
    $$('[data-alternar]').forEach(b => b.addEventListener('click', () => {
      const chave = b.dataset.alternar;
      estado.modoTabela[chave] = !estado.modoTabela[chave];
      b.textContent = t(estado.modoTabela[chave] ? 'web.painel.verGrafico' : 'web.painel.verTabela');
      if (!estado.painel) return;
      if (chave === 'mensal') desenharMensal(); else desenharSeveridade();
    }));

    // redesenha o gráfico de linha e reavalia os rótulos dos segmentos quando a largura muda
    let larguraMensal = 0;
    new ResizeObserver(([entrada]) => {
      const largura = Math.round(entrada.contentRect.width);
      if (!estado.painel || largura === larguraMensal || !largura) return;
      larguraMensal = largura;
      desenharMensal();
    }).observe($('#grafico-mensal'));
    new ResizeObserver(() => { if (estado.painel && !estado.modoTabela.severidade) ajustarRotulosSegmentos(); })
      .observe($('#grafico-severidade'));

    $('#cabecalho-tabela').addEventListener('click', ev => {
      const th = ev.target.closest('th[data-ordem]');
      if (!th) return;
      const [campo, direcao] = estado.ordem.split(',');
      estado.ordem = `${th.dataset.ordem},${campo === th.dataset.ordem && direcao === 'desc' ? 'asc' : 'desc'}`;
      estado.pagina = 0;
      montarCabecalho();
      carregarTabela();
    });
    $('#anterior').addEventListener('click', () => { estado.pagina = Math.max(0, estado.pagina - 1); carregarTabela(); });
    $('#proxima').addEventListener('click', () => { estado.pagina += 1; carregarTabela(); });
    $('#tamanho').addEventListener('change', ev => { estado.tamanho = Number(ev.target.value); estado.pagina = 0; carregarTabela(); });

    $('#novo').addEventListener('click', () => abrirFormulario(null));
    $$('[data-relatorio]').forEach(b => b.addEventListener('click', () => solicitarRelatorio(b.dataset.relatorio)));
    $$('[data-fechar]').forEach(b => b.addEventListener('click', fecharDialogo));
  }

  // ------------------------------------------------------------------ início

  async function iniciar() {
    ligarEventos();
    try {
      await carregarIdioma();
    } catch (e) {
      avisarErro(e);
    }
    if (estado.token) {
      try {
        await entrar(estado.token);
        return;
      } catch {
        sair(t('web.login.expirada'));
        return;
      }
    }
    $('#tela-login').hidden = false;
  }

  iniciar();
})();

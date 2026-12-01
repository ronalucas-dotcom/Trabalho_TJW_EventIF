# Roteiro de demonstração do EventIF

**Duração prevista: 9 min 35 s.** Separe janelas de navegador com sessões independentes para participante, os dois organizadores e administrador. Use um banco de demonstração com a Semana da Computação publicada. Antes de gravar, abra a Jornada de Extensão com a segunda conta organizadora e anote o ID real do evento exibido na URL. As credenciais estão no [README](../README.md).

| Tempo | Demonstração |
|---|---|
| 0:00–0:35 | Apresente a equipe e abra a agenda pública. Mostre as duas categorias, aplique o filtro Tecnologia e abra a Semana da Computação. Identifique a data, a programação e as vagas restantes. |
| 0:35–1:50 | Cadastre uma pessoa, entre com a nova conta e inscreva-se em uma atividade futura. Confira a inscrição e a mudança no contador público. Cancele, mostre a vaga devolvida e faça a inscrição novamente para a etapa de presença. |
| 1:50–3:20 | Na sessão da primeira organizadora, abra Meus eventos. Crie um evento em rascunho, cadastre uma oficina dentro do período, publique e mostre o evento na agenda pública. Volte à Semana da Computação e abra os inscritos da atividade escolhida. |
| 3:20–4:15 | Marque a presença da pessoa cadastrada, salve e encerre a Semana da Computação. Na sessão dessa pessoa, abra Minhas inscrições, o certificado e o PDF. Mostre também a opção Imprimir e compare a carga horária com a atividade frequentada. |
| 4:15–5:20 | Na conta administrativa, crie e renomeie uma categoria. Em Usuários, conceda o perfil de organizador à pessoa cadastrada. Faça novo login com essa pessoa e mostre os dois menus. Retire o perfil na sessão administrativa. |
| 5:20–6:05 | Entre novamente como participante e tente abrir `/admin/usuarios`. Mostre a página de acesso negado e o status HTTP 403 na aba Rede do navegador. |
| 6:05–6:55 | Entre com `organizador@eventif.test` e abra a edição de um evento próprio. Na URL `/organizador/eventos/ID/editar`, substitua apenas o ID pelo da Jornada de Extensão, pertencente ao segundo organizador. Mostre o 403 e confirme na segunda sessão que o evento continua íntegro. |
| 6:55–7:45 | Abra o pacote `model`. Mostre Usuario–Perfil, Categoria–Evento, o organizador do evento, Evento–Atividade e o vínculo da inscrição. Localize a restrição única de usuário e atividade. Explique a geração dinâmica do certificado. |
| 7:45–8:30 | Abra `SegurancaConfig` e `ContasAutenticadas`. Mostre as regras por rota, a página de login, o carregamento das autoridades pelo e-mail, o BCrypt e um formulário POST com CSRF. |
| 8:30–9:35 | Abra `EventoService`, `AtividadeService` e `InscricaoService`. Mostre o controle de proprietário, a validação das datas e a ordem dos bloqueios na reserva de vaga. Encerre com o teste de duas transações disputando a última vaga e o resultado da suíte Maven. |

Se houver dois integrantes, uma pessoa pode conduzir os fluxos até o certificado e a outra assumir a administração, as verificações de acesso e a explicação do código.

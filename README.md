# Sabor e Cia

Comanda digital para avaliação acadêmica. O Angular reaproveita a identidade visual e as imagens do projeto de origem. O Spring Boot recebe pedidos, aplica as regras de acesso e grava os dados em PostgreSQL. Os valores de ficha técnica e estoque inicial são exemplos para a avaliação.

## Executar localmente

Use Node.js 26, npm e Docker com Compose. Na raiz do projeto, crie o arquivo `.env` com duas chaves aleatórias. O exemplo abaixo gera valores locais no PowerShell.

```powershell
$senhaBanco = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
$chaveJwt = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
@("SABOR_DB_PASSWORD=$senhaBanco", "JWT_KEY=$chaveJwt") | Set-Content .env
docker compose up --build -d
npm ci
npm start
```

- [Aplicação local](http://localhost:4200)
- [Swagger local](http://localhost:8080/swagger-ui.html)
- [Especificação OpenAPI local](http://localhost:8080/v3/api-docs)

O Compose usa o banco dedicado `sabor_e_cia`, PostgreSQL 16 e perfil `avaliacao`. O administrador de demonstração exigido pela SRS é `admin@email.com` com senha `senha123`. A senha é pública e dá acesso administrativo a quem conhecer o endereço. Use essa conta com dados fictícios em ambiente isolado e troque a senha pelo perfil se compartilhar o ambiente. Em uma instalação pública regular, inicialize um banco novo com o perfil padrão e configure `SABOR_ADMIN_EMAIL` e `SABOR_ADMIN_PASSWORD` no primeiro deploy. Remova as variáveis de inicialização do administrador após a criação e use o perfil para trocar a senha.

Para executar a API fora do Docker, use Java 17+ e Maven 3.9+. Aponte `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e `SPRING_DATASOURCE_PASSWORD` para uma instância própria do Sabor e Cia, configure `JWT_KEY` em base64 com 32 bytes aleatórios e execute `mvn -f backend/pom.xml spring-boot:run`. O Swagger aceita o JWT emitido por `POST /api/auth/login` em **Authorize**.

## Publicação

| Recurso | Situação |
| --- | --- |
| GitHub | [Repositório Sabor e Cia](https://github.com/larissagabrielapr-design/SABOR-E-CIA-) |
| Cloudflare Pages | URL de produção pendente |
| API Spring Boot | URL de produção e Swagger pendentes |
| PostgreSQL gerenciado | Instância dedicada pendente |

1. Crie um repositório para este código e envie somente a pasta extraída deste pacote.
2. Crie um PostgreSQL 15+ gerenciado e exclusivo para o Sabor e Cia. Em um host Java como o Render, configure um serviço Docker com a raiz em `backend` e Dockerfile em `./Dockerfile`. Use a conexão JDBC do banco novo e configure `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`, `JWT_KEY` e `FRONT_ORIGIN` no painel do host. O Spring lê `PORT` e usa 8080 por padrão. [Docker no Render](https://render.com/docs/docker) · [PostgreSQL no Render](https://render.com/docs/postgresql-creating-connecting)
3. Crie um projeto independente no Cloudflare Pages usando a integração Git. Selecione a raiz do repositório, use `npm run build` e o diretório `dist/projetoAngular/browser`. Configure `NODE_VERSION=26` e `SABOR_API_ORIGIN` com a origem HTTPS do novo servidor Java. A função em `functions/api` encaminha as chamadas de `/api/*` ao servidor. Use a origem final do Pages no `FRONT_ORIGIN` do Spring. [Integração Git no Pages](https://developers.cloudflare.com/pages/get-started/git-integration/) · [Variáveis no Pages](https://developers.cloudflare.com/pages/functions/bindings/)
4. Teste o cardápio por URL pública, faça um pedido simulado, confirme-o pelo painel e confira o Swagger. Atualize a tabela com as URLs efetivamente verificadas.

## Estrutura e validação

- `src/` contém as telas, serviços HTTP, guards e interceptor JWT do Angular.
- `backend/` contém a API Java 17, Spring Boot 3, Spring Security, JPA, consultas PostgreSQL, validação e Flyway.
- [DER visual](docs/der.svg) e [fonte do DER](docs/der.mmd).
- Os pedidos usam o preço do servidor. Trocar a senha invalida as sessões anteriores. A confirmação grava as saídas de estoque na mesma transação. O cancelamento usa as saídas gravadas para estornar as quantidades. O recebimento da compra atualiza o custo e o estoque juntos.
- O pagamento é simulado. Links de redes sociais dependem dos endereços oficiais do restaurante. A tela de acompanhamento mostra o andamento informado pela cozinha e um esquema ilustrativo de entrega.
- `npm test -- --watch=false` verifica os componentes e as personalizações no carrinho.
- `mvn -f backend/pom.xml verify` roda testes de integração usando um PostgreSQL temporário local. Execute com usuário comum, pois o PostgreSQL rejeita inicialização como root no Linux.
- [Roteiro de avaliação e cobertura](docs/validacao.md).

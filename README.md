Guia de Configuração do Projeto (Quarkus + MongoDB)

Requisitos

Java JDK: versão 17 ou superior

Maven: 3.8+

Quarkus: 3.x

MongoDB: versão 6.x (local ou Atlas)

Node.js: 18+ (para frontend Angular)

Angular CLI: 16+

Compatível com Windows, macOS e Linux.

Etapas de Configuração

1. Instalar Dependências

Windows: baixar JDK Adoptium, instalar Maven via Apache Maven.

macOS/Linux: usar gerenciadores de pacotes (brew install openjdk maven, apt install openjdk-17-jdk maven).

Instalar Node.js Node.js Downloads.

Instalar Angular CLI:

npm install -g @angular/cli

2. Configurar Banco de Dados MongoDB

Local: instalar via MongoDB Community.

Docker:

version: '3.8'
services:
  mongo:
    image: mongo:6
    ports:
      - "27017:27017"
    volumes:
      - mongo-data:/data/db
volumes:
  mongo-data:

Rodar:

docker-compose up -d

Atlas: criar cluster em MongoDB Atlas.

3. Configurar Backend Quarkus

Criar projeto Quarkus:

mvn io.quarkus:quarkus-maven-plugin:create \
    -DprojectGroupId=com.bbdemy \
    -DprojectArtifactId=backend \
    -DclassName="com.bbdemy.CursoResource" \
    -Dpath="/cursos"

Adicionar dependências no pom.xml:

<dependency>
  <groupId>io.quarkus</groupId>
  <artifactId>quarkus-mongodb-panache</artifactId>
</dependency>
<dependency>
  <groupId>io.quarkus</groupId>
  <artifactId>quarkus-resteasy</artifactId>
</dependency>

Configurar application.properties:

quarkus.mongodb.connection-string=mongodb://localhost:27017/bbdemy
quarkus.mongodb.database=bbdemy
quarkus.http.port=8080

Rodar em modo dev:

./mvnw quarkus:dev

4. Configurar Frontend Angular

Entrar na pasta frontend:

cd frontend
npm install
ng serve

Configurar, no frontend, src/core/api.config.ts:

mudar
export const USE_MOCK_API = true;
para 
export const USE_MOCK_API = false; 
para utilizar os dados do Banco de dados;

O banco de dados sendo utilizado é o Atlas Database, do MongoBD, para alterar ele entre em:
src/main/resources/application.properties
e altere a linha 24 para o seu link de conexão fornecido pelo Atlas.

Rodar em http://localhost:4200.

Boas Práticas de Versionamento

Usar Conventional Commits (feat:, fix:, chore:).

Criar branches por feature (feature/nome).

PRs revisados antes de merge.

Nunca versionar credenciais ou .env.

Adicionar .gitignore para backend e frontend.

Links Úteis

Quarkus Documentation
https://quarkus.io/guides/

MongoDB Documentation
https://www.mongodb.com/pt-br/docs/

Angular Documentation
https://angular.dev/

Node.js Documentation
https://nodejs.org/docs/latest/api/

## Inclusão de aulas e materiais

As aulas e seus conteúdos são subdocumentos do curso no MongoDB. Crie uma aula com `POST /api/v1/courses/{courseId}/aulas`; o corpo deve incluir ao menos um conteúdo do tipo `VIDEO`.

```json
{
  "titulo": "Introdução ao Spring",
  "ordem": 1,
  "conteudos": [
    {
      "titulo": "Visão geral",
      "tipo": "VIDEO",
      "ordem": 1,
      "urlMaterial": "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
      "duracaoSegundos": 600,
      "resumo": "Conceitos iniciais do curso",
      "embedding": [0.12, 0.34]
    }
  ]
}
```

Adicione outros materiais em `POST /api/v1/courses/{courseId}/aulas/{aulaId}/contents`. A aula precisa continuar contendo pelo menos um conteúdo `VIDEO`; `embedding` é uma lista de números. Ambos os endpoints exigem perfil `PROFESSOR` ou `ADMIN`.

Com este guia, o time pode preparar o ambiente de desenvolvimento em Windows, macOS ou Linux e iniciar o trabalho no repositório com segurança e boas práticas.

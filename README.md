Backend - Spring Boot

Requisitos

JDK 17 ou superior

Maven ou Gradle

MongoDB Atlas ou local

Instalação

cd backend
./mvnw clean install

Execução

./mvnw spring-boot:run

A aplicação estará disponível em http://localhost:8080.

Configuração

No arquivo application.properties:

spring.data.mongodb.uri=mongodb://localhost:27017/meuBanco
server.port=8080

Estrutura

src/main/java → código fonte

src/main/resources → configurações

Endpoints principais

GET /cursos → lista cursos

POST /cursos → cria curso

Observações

CORS habilitado para http://localhost:4200

Usar profiles (application-dev.yml) para ambiente local

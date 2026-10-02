
// Regras de negócio
String hash = BCrypt.hashpw(password, BCrypt.gensalt());
boolean valid = BCrypt.checkpw(password, hash);

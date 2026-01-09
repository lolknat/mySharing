# SC-Proj01

# Compile
mkdir bin
javac -d bin src/mySharingClient.java src/mySharingServer.java
jar cfe mySharingServer.jar mySharingServer -C bin .
jar cfe mySharingClient.jar mySharingClient -C bin mySharingClient.class

# Executing
java -jar mySharingServer.jar <port>
java -jar mySharingClient.jar <host>:<port> <user> <passwd>
Exemplo:
java -jar mySharingServer.jar 12345
java -jar mySharingClient.jar localhost:12345 utilizador passe

# Limitations
Pode dar um pequeno erro a executar "mkdir bin" caso o diretório já exista, mas funciona normalmente se executar os outros comandos na mesma

# Authors and acknowledgment
fc54555 Pedro Júnior
fc58435 Pedro Elias


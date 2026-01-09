/*
 * Permitir a criação de workSpaces - done
 * Adição de utilizadores aos WS - done
 * Upload de ficheiros - done
 * Download de ficheiros - done
 * Remoção de ficheiros do WS - done
 * Autenticar utilizadores - done
*/

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Scanner;

//isto faz com que cada workspace tenha varios users, sendo o primeiro deles o Owner.


public class mySharingServer{

    private HashMap<String,String> accesses;
    private HashMap<String,List<String>> workspacesList;

    public static void main(String[] args) throws FileNotFoundException{
        mySharingServer server = new mySharingServer();
        if(args[0].isEmpty()){
            server.innitServer(12345);
        }else{
            server.innitServer(Integer.parseInt(args[0]));
        }
        
    }

    public void innitServer(int port) throws FileNotFoundException{
        ServerSocket sSoc = null;
        creatDirectory("server");
        File fUsers = new File("server/users.txt");
        File fWS = new File("server/workspaces.txt");

        //verifica se ja ha users guardados, se sim, importamos esses users
        if(fUsers.exists()){
            this.accesses = getUsers(fUsers);
            this.workspacesList = getWorkspaces(fWS);
        }else{
            this.accesses = new HashMap<>();
            this.workspacesList = new HashMap<>();
        }
        try{
            sSoc = new ServerSocket(port);
            while(true){
                try{
                    Socket inSoc = sSoc.accept();
                    ServerThread newServerThread = new ServerThread(inSoc);
                    newServerThread.start();
                }catch(IOException e){
                    e.printStackTrace();
                }
            }
            //sSoc.close();
        
        }catch(IOException e){
            System.err.println(e.getMessage());
            System.exit(-1);
        }  
    }

    /**
    * Ainda tenho que verificar se aqui vai ser boolean ou não, porque pode não estar autenticcado porque a psswd esta errada, não necessáriamente um novo utilizador
    * @throws FileNotFoundException 
    */
    public boolean checkUser(String user, String pass) throws FileNotFoundException{
        if(this.accesses.containsKey(user)){
            if(this.accesses.get(user).equals(pass)){
                return true;
            }
            return false;

        }else{
            return registUser(user, pass);
        }
    }


    /**
     * Função para registar um usuario e criar um workspace para esse meso usuario
     * @param user usuaria a ser registado
     * @param pass palavra pass do usuaria para autenticação
     * @return retorna um bool de acordo com o sucesso das operações
     */
    //experimentar utilizar o createWs em vez de criar o workspace manualmente
    private boolean registUser(String user, String pass){
        
        this.accesses.put(user,pass);

        //atualiza o ficheiro dos users
        try(FileOutputStream fos = new FileOutputStream("server/users.txt", true)){
            fos.write((user+":"+pass + "\n").getBytes());
            fos.close();
        }catch(IOException e){
            e.printStackTrace();
        }

        String ws = String.format("workspace%03d", this.workspacesList.size()+1);
        //Criar um workspace
        createWs(user, ws);

        return true;
    }

    /**
     * Função para criar um workspace, criando tambem um diretorio proprio para esse workspace
     * @param owner dono do workspace que ira ser criado
     * @return retorna uma string relativa ao sucesso da operação.
     */
    public String createWs(String owner, String wsName){

        List<String> users = new ArrayList<>();
        users.add(owner);

        workspacesList.put(wsName, users);

        //criar uma string que representa um workspace para escrever no ficheiro do tipo 'wsName:owner,user1,...'
        StringBuilder sb = new StringBuilder();
        sb.append(wsName).append(":").append(owner).append("\n");

        try (FileOutputStream fos = new FileOutputStream("server/workspaces.txt", true)){
            fos.write(sb.toString().getBytes());
        } catch (Exception e) {
            e.printStackTrace();
        }
        //cria um diretorio para o workspace
        creatDirectory("server/"+wsName);

        return "OK";
    }
    /**
     * Função que adiciona um utilizador ao workspace inserido
     * @param owner owner do workspace que tem permição para inserir users
     * @param user user a ser adicionado no workspace
     * @param wsName nome do workspace onde vai ser adicionado um user
     * @return retorna uma string relativamente ao sucesso da inserção
          * @throws FileNotFoundException 
          */
         public String addUser(String owner,String user, String wsName) throws FileNotFoundException{
        String success = "OK";
        if(!this.workspacesList.containsKey(wsName)){
            return "NOWS # workspace nao existe";
        }else if(!this.workspacesList.get(wsName).get(0).equals(owner)){
            return "NOPERM # sem permissões";
        }else if(!this.accesses.containsKey(user)){
            return "NOUSER # user nao existe";
        }
        //adiciono o user ao hashMap
        this.workspacesList.get(wsName).add(user);
        //atualizar a linha no ficheiro
        //assumi que wsName = workspacennn

        //TODO: MAPEAR O FICHEIRO DOS WORKSPACES PARA ENCONTRAR A LINHA, NAO ASSUMIR O NR DOS WS
        File f = new File("server/workspaces.txt");
        Scanner sc = new Scanner(f);
        int i = 0;
        while (sc.hasNext()) {
            String[] line = sc.nextLine().split(":");
            if(line[0].equals(wsName)) {
                break;
            }
            i++;
        }

        sc.close();
        //addLine(Integer.parseInt(wsName.replaceAll("\\D", ""))-1, "server/workspaces.txt", user);
        addLine(i, "server/workspaces.txt", user);
        return success;
    }


    /**
     * Função auxiliar que adiciona / atualiza uma linha do ficheiro workspace.txt
     * @param line o numero da linha a ser atualizada/alterada
     * @param fileName nome do ficheiro workspace.txt
     * @param user user a ser adicionado na linha do ficheiro
     */
    private static void addLine(int line, String fileName, String user){
        try {
            List<String> allLines = Files.readAllLines(Paths.get(fileName));

            if (line < allLines.size()) {
                allLines.set(line, allLines.get(line)+","+user);
            }else{
                System.out.println("Linha não encontrada");
                return;
            }
            Files.write(Paths.get(fileName), allLines, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Funcão para fazer upload de um ou mais ficheiros para dentro de um WorkSpace selecionado
     * @param client nome do cliente que tenta fazer upload
     * @param wsName nome do WorkSpace selecionado
     * @param fileNames lista com nomes de fichieros a se dar upload para o servidor
     * @param arq array com o conteudo do ficheiro a ser inserido no ws
     * @return "OK" para cada ficheiro dado upload com sucesso ou "Não existe" caso contŕario.
     * "NOWS" Caso não exista o WorkSpace selecionado ou "NOPERM" caso a pessoa não tenha permissões
     */
    public String upload(String client, String wsName, String fileName, byte[] arq){
        if(!this.workspacesList.containsKey(wsName)){
            return "NOWS # workspace nao existe";
        }else if(!this.workspacesList.get(wsName).contains(client)){
            return "NOPERM # sem permissões";
        }else {
            File f = new File("server/"+wsName+"/"+fileName);
            try (FileOutputStream fosUp= new FileOutputStream(f)){
                fosUp.write(arq);
                fosUp.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
            return "OK";
        }
    }

    /**
     * Função que faz o download de um ficheiro do workspace para o cliente
     * @param client o utilizador que tenta fazer o download
     * @param wsName o workspace de onde o download vai ser feito
     * @param fileName o nome do ficheiro a ser feito download
     * @return uma string relativamente ao sucesso do download do ficheiro
     */
    public String download(String client, String wsName, String fileName, ObjectOutputStream oop){
        if(!this.workspacesList.containsKey(wsName)){
            return "NOWS # workspace nao existe";
        }else if(!this.workspacesList.get(wsName).contains(client)){
            return "NOPERM # sem permissões";
        }else {
            File f = new File("server/"+wsName+"/"+fileName);
            if(f.exists()){
                try(FileInputStream fisDw = new FileInputStream(f)){
                    long size = f.length();
                    byte[] buf;
                    if(size < Integer.MAX_VALUE){
                        buf = new byte[(int) size];
                    }
                    buf = new byte[(int) size];
                    //repartir por vários byte buffers
                    //enviar o artigo para o cliente
                    fisDw.read(buf);
                    oop.writeObject(buf);
                    fisDw.close();
                }catch(IOException e){
                    e.printStackTrace();
                }
                return fileName+"# ficheiro transferido";
            }
            return fileName+": Não existe no workspace"; 
        }
    }


    /**
     *Função que remove um ficheiro de um workspace existente, se o ficheiro existir, e se o user tiver perms 
     * @param client o utilizador que tenta remover o programa
     * @param wsName o workspace de onde o ficheiro tem que ser removido
     * @param fileName o nome do ficheiro a ser removiro
     * @return uma string relativamente ao sucesso da remoção do ficheiro
     * 
     */
    public String remove(String client, String wsName, String fileName){
        if(!this.workspacesList.containsKey(wsName)){
            return "NOWS # workspace nao existe";
        }else if(!this.workspacesList.get(wsName).contains(client)){
            return "NOPERM # sem permissões";
        }else {
            File f = new File("server/"+wsName+"/"+fileName);
            if(f.exists()){
                if(f.delete()){
                    return "OK # ficheiro "+fileName+" removido.";
                }else{
                    return "NOK # falha ao deletar ficheiro: "+fileName;
                }
            }
            return "O ficheiro "+ fileName+ " não existe no workspace indicado";
        }

    }

    /**
     * Cria uma string com a lista dos workspaces em que um usuario está inserido.
     * @param user usuario em questão
     * @return string com a lista dos workspaces
     */
    public String listWs(String user){
        StringBuilder s = new StringBuilder();
        s.append("{ ");
        for (String ws : this.workspacesList.keySet()) {
            if(this.workspacesList.get(ws).contains(user)){
                s.append(ws);
                s.append(", ");
            }
        }
        s.delete(s.length()-2, s.length()-1);
        s.append(" }");
        
        return s.toString();
    }


    public String listDir(String user, String wsName){
        if(!this.workspacesList.containsKey(wsName)){
            return "NOWS # workspace nao existe";
        }else if(!this.workspacesList.get(wsName).contains(user)){
            return "NOPERM # sem permissões";
        }else{ 
            StringBuilder sb = new StringBuilder();
            sb.append("Ficheiros em ");
            sb.append(wsName);
            sb.append(": ");
            sb.append("{  ");
            File directory = new File("server/"+wsName); 
            File[] files = directory.listFiles();

            for(File file: files){
                sb.append(file.getName() + ", ");
            }

            sb.delete(sb.length()-2, sb.length()-1);
            sb.append(" }");
            return sb.toString();
        }
    }



    public void creatDirectory(String wsName){
        Path path = Paths.get(wsName);
        try{
            Files.createDirectory(path);
            System.out.println("Directory created -> " + wsName);
        }catch(IOException e){
            System.err.println("Directory not created" + e.getMessage());
        }

    }

    /**
     * Create a hashmap with the user and passwd to validate the acceses to server
     * @param f a file where the data is saved
     * @return a hashmap created and filled
     */
    private static HashMap<String, String> getUsers(File f) throws FileNotFoundException{
        Scanner sc = new Scanner(f);
        HashMap<String, String> accesses = new HashMap<String, String>();
        while(sc.hasNext()){
            String[] cred = sc.nextLine().split(":");
            accesses.put(cred[0], cred[1]);
        }
        sc.close();
        return accesses;
    }

    /**
     * Create a hashmap with all the workspaces and the correspondent users, to facilitate the validation to the actions.
     * @param f file where the data is saved
     * @return the hashmap created and filled
     */
    private static HashMap<String, List<String>> getWorkspaces(File f) throws FileNotFoundException{
        Scanner sc = new Scanner(f);
        HashMap<String, List<String>> ws = new HashMap<>();
        while(sc.hasNext()){
            String line = sc.nextLine();
            String name = line.split(":")[0];
            List<String> users = new ArrayList<>();
            ws.put(name, users);
            String[] userNames = line.split(":")[1].split(",");
            for (String user : userNames) {
                ws.get(name).add(user);
            } 
        }
        sc.close();
        return ws;
    }

    class ServerThread extends Thread {

		private Socket socket = null;

		ServerThread(Socket inSoc) {
			socket = inSoc;
			System.out.println("thread do server para cada cliente");
		}

        public void run(){
            try {
                ObjectOutputStream outStream = new ObjectOutputStream(socket.getOutputStream());
                outStream.flush();
                ObjectInputStream inStream = new ObjectInputStream(socket.getInputStream());
                try{
                    String user = (String)inStream.readObject();
                    String psswd = (String)inStream.readObject();
                    
                    boolean newUser = checkUser(user, psswd);
                    outStream.writeObject(newUser);
                    while (!newUser) {
                        user = (String)inStream.readObject();
                        psswd = (String)inStream.readObject();
                        newUser = checkUser(user, psswd);
                        outStream.writeObject(newUser);
                    }
                    
                    while (newUser) { // tenho que verificar enquanto o user esta ativo, n sei ainda como fazer
                        try {

                            String command = (String)inStream.readObject();
                        
                            switch (command) {
                                case "CREATE":
                                    String wsNameCreate = (String)inStream.readObject();
                                    outStream.writeObject(createWs(user, wsNameCreate));
                                    break;
                                case "ADD":
                                    String userAdd = (String)inStream.readObject();
                                    String wsNameAdd = (String)inStream.readObject();
                                    outStream.writeObject(addUser(user, userAdd, wsNameAdd));
                                    break;
                                case "UP": //para o up, o cliente tem que mandar a quantidade de arquivos a enviar, depois o nome e o array de bytes respetivamente
                                    System.out.println("umMain comand: "+command);
                                    int qndtUp = (Integer)inStream.readObject();
                                    System.out.println("umMain qntUP: "+qndtUp);
                                    String wsNameUp = (String)inStream.readObject();
                                    System.out.println("umMain wsNAme: "+wsNameUp);
                                    //verificar se tem perms para fazer UP
                                    for(int i = 0; i<qndtUp; i++){
                                        String arqName = (String)inStream.readObject();
                                        System.out.println("umMain arqname: "+arqName);
                                        byte[] file = (byte[])inStream.readObject();
                                        outStream.writeObject(upload(user, wsNameUp, arqName, file));
                                    }
                                    break;

                                case "DW":
                                    int qndtDw = (Integer)inStream.readObject();
                                    String wsNameDw = (String)inStream.readObject();
                                    //verificar se tem perms para fazer DW
                                    for(int i=0; i<qndtDw; i++){
                                        String arqNameDw = (String)inStream.readObject();
                                        String s = download(user, wsNameDw, arqNameDw, outStream);
                                        outStream.writeObject(s);
                                    }
                                    break;

                                case "RM":
                                    int qntdRM = (Integer)inStream.readObject();
                                    String wsNameRM = (String)inStream.readObject();

                                    for(int i=0; i<qntdRM; i++){
                                        String arqNameRM = (String)inStream.readObject();
                                        outStream.writeObject(remove(user, wsNameRM, arqNameRM));
                                    }
                                    break;

                                case "LW":
                                    outStream.writeObject(listWs(user));
                                    break;

                                case "LS":
                                    String wsNameLs = (String)inStream.readObject();
                                    outStream.writeObject(listDir(user, wsNameLs));
                                    break;

                                default:
                                    String msg = "Comando não reconhecido!" + command;
                                    outStream.writeObject(msg);
                                    break;
                            }
                        } catch (IOException | ClassNotFoundException e) {
                            System.err.println("Erro na comunicação. Tentando continuar...");
                            break;
                        }
                    }
                }catch(ClassNotFoundException e1){
                    System.err.print("e1");
                    e1.printStackTrace();
                }
                
            } catch (IOException e2) {
                System.err.println("e2");
                e2.printStackTrace();
            }
            
        }
    }
}
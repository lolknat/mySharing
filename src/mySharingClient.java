import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Scanner;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class mySharingClient {

    public static void main(String args[]){
        //Enquanto a ligação estiver, aparece o menu e a pessoa faz a sua escolha.
        Scanner sc = new Scanner(System.in);
        creatDirectory("client");
        
        try {
            
            Object[] s = connectToServer(args[0], args[1], args[2], sc);
            Socket so = (Socket) s[0];
            String user = s[3].toString();
            creatDirectory("client/" + user);
            try {
                ObjectOutputStream out = (ObjectOutputStream) s[1];
                ObjectInputStream in = (ObjectInputStream) s[2];

                if (so == null) {
                    System.err.println("Falha ao conectar ao servidor. Encerrando cliente...");
                    return;
                }
                
                while(true){
                    if(so.isClosed()){
                        System.out.println("A conexão foi fechada inesperadamente.");
                        break;
                    }
                    
                    menu();
                    System.out.print("Comando -> ");
                    String input = sc.next().toUpperCase();

                    //Experimentar com cases, chamar as funcoes la em baixo.
                    switch (input){
                        case "UP":
                            up(sc, out, in, user);
                            break;
                        case "RM":
                            rm(sc, out, in);
                            break;
                        case "DW":
                            dw(sc, out, in, user);
                            break;
                        case "ADD":
                            add(sc, out, in);
                            break;
                        case "CREATE":
                            createWs(sc, out, in);
                            break;
                        case "LW":
                            lw(sc, out, in);
                            break;
                        case "LS":
                            ls(sc, out, in);
                            break;
                        default:
                            System.out.println("Comando inválido. Insira outra vez.");
                            sc.nextLine();
                            break;
                    }
                }
                in.close();
                out.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
            so.close();            
        } catch (Exception e) {
            e.printStackTrace();
        }
        sc.close();
    }

    /**
     * Conecta o cliente ao servidor usando as credenciais fornecidas.
     * @param serverAdress Endereço do servidor no formato "host:porta".
     * @param user Nome do usuário.
     * @param pass Senha do usuário.
     * @param sc Scanner para entrada do usuário.
     * @return Um array de objetos contendo o Socket, ObjectOutputStream e ObjectInputStream.
     */
    public static Object[] connectToServer(String serverAdress, String user, String pass, Scanner sc){
        String[] creds = serverAdress.split(":");
        int port = (creds.length > 1) ? Integer.parseInt(creds[1]) : 12345;

        try {
            Socket cliS = new Socket(creds[0], port);
            ObjectOutputStream out = new ObjectOutputStream(cliS.getOutputStream());
            ObjectInputStream in = new ObjectInputStream(cliS.getInputStream());

            out.writeObject(user);
            out.writeObject(pass);
            out.flush();

            boolean response = (Boolean)in.readObject(); //server response

            while (!response) {
                System.out.println("Credenciais erradas. Tente outra vez.");
                System.out.print("User: ");
                user = sc.next();
                System.out.print("Passwd: ");
                pass = sc.next();

                out.writeObject(user);
                out.writeObject(pass);
                response = (Boolean) in.readObject();
            }

            if (response) {
                System.out.println("Autenticado com sucesso: " + response);

                return new Object[]{cliS, out, in, user};
            }
            cliS.close();         
        } catch(IOException | ClassNotFoundException e){
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Exibe o menu de comandos disponíveis para o usuário.
     */
    public static void menu() {
        String mng = "===================================\n"+
                     "CREATE <ws> \n" +
                     "ADD <user1> <ws> \n" +
                     "UP <ws> <file1> .. <filen>\n" +
                     "DW <ws> <file1> .. <filen>\n" +
                     "RM <ws> <file1> .. <filen>\n" +
                     "LW \n" +
                     "LS <ws> \n" +
                     "CTRL+C to EXIT (para fechar o cliente)\n"+
                     "====================================";
        System.out.println(mng);
    }

    /**
     * Cria um novo workspace no servidor.
     * @param sc Scanner para entrada do usuário.
     * @param out ObjectOutputStream para enviar dados ao servidor.
     * @param in ObjectInputStream para receber dados do servidor.
     * @throws IOException Se ocorrer um erro de comunicação com o servidor.
     * @throws ClassNotFoundException Se a resposta do servidor não puder ser interpretada.
    */
    public static void createWs(Scanner sc, ObjectOutputStream out, ObjectInputStream in)
    throws IOException, ClassNotFoundException {
        String wsName = sc.next();
        out.writeObject("CREATE");
        out.writeObject(wsName);
        System.out.println("Server: " + in.readObject());
    }

    /**
     * Adiciona um usuário a um workspace existente.
     * @param sc Scanner para entrada do usuário.
     * @param out ObjectOutputStream para enviar dados ao servidor.
     * @param in ObjectInputStream para receber dados do servidor.
     * @throws IOException Se ocorrer um erro de comunicação com o servidor.
     * @throws ClassNotFoundException Se a resposta do servidor não puder ser interpretada.
     */
    public static void add(Scanner sc, ObjectOutputStream out, ObjectInputStream in)
    throws IOException, ClassNotFoundException {
        String user = sc.next();
        String ws = sc.next();

        out.writeObject("ADD");
        out.writeObject(user);
        out.writeObject(ws);
    
        String response = (String) in.readObject();
        System.out.println("Server: " + response);
    }

    /**
     * Faz o upload de um ou mais ficheiros para um workspace no servidor.
     * @param sc Scanner para entrada do usuário.
     * @param out ObjectOutputStream para enviar dados ao servidor.
     * @param in ObjectInputStream para receber dados do servidor.
     * @param user Nome do utilizador autenticado de momento.
     * @throws IOException Se ocorrer um erro de leitura do ficheiro ou de comunicação com o servidor.
     * @throws ClassNotFoundException Se a resposta do servidor não puder ser interpretada.
     */
    public static void up(Scanner sc, ObjectOutputStream out, ObjectInputStream in, String user) throws IOException, ClassNotFoundException {
        String[] args = sc.nextLine().trim().split(" ");
        int numFiles = 0;
        out.writeObject("UP");
        for(int i = 1; i <= args.length-1; i++){
            String filePath = "client/" + user + "/" + args[i];
            File file = new File(filePath);

            if (file.exists()) {
                numFiles++;
            }
        }
        out.writeObject(numFiles);
        System.out.println("upload func numfiles: "+numFiles);
        out.writeObject(args[0]);
        System.out.println("upload func ws name: "+args[0]);

        for (int i = 1; i <= numFiles; i++) {
            String filePath = "client/" + user + "/" + args[i];
            File file = new File(filePath);

            if (!file.exists()) {
                String[] path = filePath.split("/");
                System.out.println(path[path.length -1] + ": Não existe");
                continue;
            }

            byte[] fileData = new byte[(int) file.length()];
            FileInputStream fis = new FileInputStream(file);
            fis.read(fileData);
            fis.close();

            out.writeObject(file.getName());
            out.writeObject(fileData);
            System.out.println(file.getName()+": " + in.readObject());
        }
    }

    /**
     * Faz o download de um ficheiro de um workspace do servidor.
     * @param sc Scanner para entrada do usuário.
     * @param out ObjectOutputStream para enviar dados ao servidor.
     * @param in ObjectInputStream para receber dados do servidor.
     * @param user Nome do utilizador autenticado de momento.
     * @throws IOException Se ocorrer um erro de escrita do ficheiro ou de comunicação com o servidor.
     * @throws ClassNotFoundException Se a resposta do servidor não puder ser interpretada.
     */
    public static void dw(Scanner sc, ObjectOutputStream out, ObjectInputStream in, String user) throws IOException, ClassNotFoundException {
        String[] args = sc.nextLine().trim().split(" ");
        String wsName = args[0];
        out.writeObject("DW");
        out.writeObject(args.length -1);
        out.writeObject(wsName);
        for (int i = 1; i < args.length; i++) {
            out.writeObject(args[i]);
            //adicionar um if statement caso seja uma string da erro.
            Object resp = in.readObject();
            if(resp instanceof byte[]){
                byte[] fileData = (byte[])resp;
                File f = new File("client/" + user + "/" + args[i]);
                FileOutputStream fos = new FileOutputStream(f);
                fos.write(fileData);
                fos.close();
                System.out.println(in.readObject());
            }else {
                System.out.println(resp);
            }
            
        }
    }

    /**
     * Remove um ou mais ficheiros de um workspace no servidor.
     * @param sc Scanner para entrada do usuário.
     * @param out ObjectOutputStream para enviar dados ao servidor.
     * @param in ObjectInputStream para receber dados do servidor
     * @throws IOException Se ocorrer um erro de comunicação com o servidor.
     * @throws ClassNotFoundException Se a resposta do servidor não puder ser interpretada
     */
    public static void rm(Scanner sc, ObjectOutputStream out, ObjectInputStream in) throws IOException, ClassNotFoundException {
        String[] args = sc.nextLine().trim().split(" ");
        String wsName = args[0];
        out.writeObject("RM");
        out.writeObject(args.length-1);
        out.writeObject(wsName);
        for (int i = 1; i < args.length; i++) {
            out.writeObject(args[i]);
            System.out.println(in.readObject());
        }
    }

    /**
     * Lista todos os workspaces disponíveis para o usuário.
     * @param sc Scanner para entrada do usuário.
     * @param out ObjectOutputStream para enviar dados ao servidor.
     * @param in ObjectInputStream para receber dados do servidor.
     * @throws IOException Se ocorrer um erro de comunicação com o servidor.
     * @throws ClassNotFoundException Se a resposta do servidor não puder ser interpretada.
     */
    public static void lw(Scanner sc, ObjectOutputStream out, ObjectInputStream in) throws IOException, ClassNotFoundException {
        out.writeObject("LW");
        System.out.println("Workspaces: " + in.readObject());
    }

    /**
     * Lista todos os ficheiros dentro de um workspace específico.
     * @param sc Scanner para entrada do usuário.
     * @param out ObjectOutputStream para enviar dados ao servidor.
     * @param in ObjectInputStream para receber dados do servidor.
     * @throws IOException Se ocorrer um erro de comunicação com o servidor.
     * @throws ClassNotFoundException Se a resposta do servidor não puder ser interpretada.
     */
    public static void ls(Scanner sc, ObjectOutputStream out, ObjectInputStream in) throws IOException, ClassNotFoundException {
        String wsName = sc.next();
        out.writeObject("LS");
        out.writeObject(wsName);
        System.out.println(in.readObject());
    }

    public static void creatDirectory(String wsName){
        Path path = Paths.get(wsName);
        try{
            Files.createDirectory(path);
            System.out.println("Directory created ->" + wsName);
        }catch(IOException e){
            System.err.println("Directory not created" + e.getMessage());
        }
    }
}
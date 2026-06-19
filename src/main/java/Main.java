import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.nio.file.Paths;
import java.io.PrintWriter;

public class Main {
    static File findExecutable(String command) {
    String pathEnv = System.getenv("PATH");

    for (String dir : pathEnv.split(File.pathSeparator)) {
        File file = new File(dir, command);

        if (file.exists() && file.isFile() && file.canExecute()) {
            return file;
        }
    }

    return null;
}

static String[] parseCommand(String input) {
    java.util.List<String> args = new java.util.ArrayList<>();

    StringBuilder current = new StringBuilder();

    boolean inSingleQuotes = false;
    boolean inDoubleQuotes = false;

    for (int i = 0; i < input.length(); i++) {

        char c = input.charAt(i);

        if (c == '\\') {

            if (!inSingleQuotes && !inDoubleQuotes) {

                if (i + 1 < input.length()) {
                    current.append(input.charAt(i + 1));
                    i++;
                }

            } else if (inDoubleQuotes) {

                if (i + 1 < input.length()) {

                    char next = input.charAt(i + 1);

                    if (next == '"' || next == '\\') {
                        current.append(next);
                        i++;
                    } else {
                        current.append('\\');
                    }

                } else {
                    current.append('\\');
                }

            } else {

                // Inside single quotes: backslash is literal
                current.append('\\');
            }
        }

        else if (c == '\'' && !inDoubleQuotes) {
            inSingleQuotes = !inSingleQuotes;
        }

        else if (c == '"' && !inSingleQuotes) {
            inDoubleQuotes = !inDoubleQuotes;
        }

        else if (Character.isWhitespace(c)
                && !inSingleQuotes
                && !inDoubleQuotes) {

            if (current.length() > 0) {
                args.add(current.toString());
                current.setLength(0);
            }
        }

        else {
            current.append(c);
        }
    }

    if (current.length() > 0) {
        args.add(current.toString());
    }

    return args.toArray(new String[0]);
}
static class Job {
    int jobNumber;
    long pid;
    String command;
    Process process;

    Job(int jobNumber, long pid, String command, Process process) {
        this.jobNumber = jobNumber;
        this.pid = pid;
        this.command = command;
        this.process = process;
    }
}
static void reapJobs() {

    List<Job> completedJobs = new ArrayList<>();

    for (int i = 0; i < jobs.size(); i++) {

        Job job = jobs.get(i);

        if (!job.process.isAlive()) {

            String marker = " ";

            if (i == jobs.size() - 1) {
                marker = "+";
            } else if (i == jobs.size() - 2) {
                marker = "-";
            }

            String commandWithoutAmpersand =
                job.command.replaceFirst("\\s*&\\s*$", "");

            System.out.printf(
                "[%d]%s  %-24s%s%n",
                job.jobNumber,
                marker,
                "Done",
                commandWithoutAmpersand
            );

            completedJobs.add(job);
        }
    }

    jobs.removeAll(completedJobs);
}
static void showJobs() {

    List<Job> completedJobs = new ArrayList<>();

    for (int i = 0; i < jobs.size(); i++) {

        Job job = jobs.get(i);

        char marker = ' ';

        if (i == jobs.size() - 1) {
            marker = '+';
        } else if (i == jobs.size() - 2) {
            marker = '-';
        }

        if (job.process.isAlive()) {

            System.out.printf(
                "[%d]%c  %-24s%s%n",
                job.jobNumber,
                marker,
                "Running",
                job.command
            );

        } else {

            String commandWithoutAmpersand =
                job.command.replaceFirst("\\s*&\\s*$", "");

            System.out.printf(
                "[%d]%c  %-24s%s%n",
                job.jobNumber,
                marker,
                "Done",
                commandWithoutAmpersand
            );

            completedJobs.add(job);
        }
    }

    jobs.removeAll(completedJobs);
}
static int getNextJobNumber() {

    int number = 1;

    while (true) {

        boolean used = false;

        for (Job job : jobs) {

            if (job.jobNumber == number) {
                used = true;
                break;
            }

        }

        if (!used) {
            return number;
        }

        number++;
    }
}
static void executePipeline(String[] parts, String currentDirectory) throws Exception {


    List<List<String>> commands = new ArrayList<>();

    List<String> current = new ArrayList<>();


    for(String part : parts){

        if(part.equals("|")){

            commands.add(current);
            current = new ArrayList<>();

        }
        else {

            current.add(part);

        }

    }


    commands.add(current);



    List<Process> processes = new ArrayList<>();


    Process previous = null;



    for(int i = 0; i < commands.size(); i++){


        List<String> cmd = commands.get(i);


        String[] array =
            cmd.toArray(new String[0]);


        String builtin =
            runBuiltin(array);



        Process process;



        if(builtin != null){


            process = new ProcessBuilder("cat").start();


            process.getOutputStream()
                   .write(builtin.getBytes());


            process.getOutputStream()
                   .close();


        }

        else {


            ProcessBuilder pb =
                new ProcessBuilder(cmd);


            pb.directory(new File(currentDirectory));


            process = pb.start();

        }



        // connect previous command -> current command

        if(previous != null){


            Process old = previous;


Thread pipe = new Thread(() -> {

    try {

        java.io.InputStream in =
            old.getInputStream();

        java.io.OutputStream out =
            process.getOutputStream();


        byte[] buffer = new byte[1024];

        int count;


        while((count = in.read(buffer)) != -1){

            out.write(buffer,0,count);

            out.flush();

        }


        out.close();


    } catch(Exception e){

    }

});


            pipe.start();

        }


        processes.add(process);


        previous = process;

    }



    // print final command output

    Process last =
        processes.get(processes.size()-1);

java.io.InputStream input = last.getInputStream();

byte[] buffer = new byte[1024];

int n;

while((n = input.read(buffer)) != -1){

    System.out.write(buffer,0,n);
    System.out.flush();

}
    // wait for everything
last.waitFor();


for(Process p : processes){

    if(p != last && p.isAlive()){

        p.destroy();

    }

}

}
static String runBuiltin(String[] command) {

    if(command[0].equals("echo")) {

        StringBuilder result = new StringBuilder();

        for(int i = 1; i < command.length; i++) {

            if(i > 1)
                result.append(" ");

            result.append(command[i]);
        }

        return result.toString() + "\n";
    }


    if(command[0].equals("type")) {

        if(command.length > 1) {

            String cmd = command[1];


            if(cmd.equals("exit") ||
               cmd.equals("echo") ||
               cmd.equals("type") ||
               cmd.equals("pwd") ||
               cmd.equals("cd") ||
               cmd.equals("jobs")) {

                return cmd + " is a shell builtin\n";
            }


            File executable = findExecutable(cmd);

            if(executable != null){

                return cmd + " is " 
                    + executable.getAbsolutePath()
                    + "\n";

            }


            return cmd + ": not found\n";
        }
    }


    return null;
}
static List<Job> jobs = new ArrayList<>();
    public static void main(String[] args) throws Exception {
        /* TODO: Uncomment the code below to pass the first stage */
        // System.out.print("$ ");

         Scanner sc = new Scanner(System.in);
        // String input = sc.nextLine();
        // System.out.println(input + ": command not found");
         String currentDirectory = System.getProperty("user.dir");
         while (true) {
            reapJobs();
            System.out.print("$ ");
            String inputs = sc.nextLine();
            if(inputs.equals("exit")) {
                break;
            }
               else if(inputs.contains("|")) {

                String[] pipeParts = parseCommand(inputs);

                executePipeline(pipeParts, currentDirectory);

                continue;

    }
            else if (inputs.startsWith("echo ")) {

    String[] parts = parseCommand(inputs);

    String outputFile = null;
    String errorFile = null;
    int redirectIndex = -1;
    boolean appendOutput = false;
    boolean appendError = false;

   for (int i = 0; i < parts.length; i++) {

    if (parts[i].equals(">") || parts[i].equals("1>")) {
        redirectIndex = i;
        outputFile = parts[i + 1];
        break;
    }
     if (parts[i].equals(">>") || parts[i].equals("1>>")) {
        redirectIndex = i;
        outputFile = parts[i + 1];
        appendOutput = true;
        break;
    }

    if (parts[i].equals("2>")) {
        redirectIndex = i;
        errorFile = parts[i + 1];
        break;
    }
    if (parts[i].equals("2>>")) {
        redirectIndex = i;
        errorFile = parts[i + 1];
        appendError = true;
        break;
    }
}

    StringBuilder result = new StringBuilder();

    int end = (redirectIndex == -1) ? parts.length : redirectIndex;

    for (int i = 1; i < end; i++) {
        if (i > 1) {
            result.append(" ");
        }
        result.append(parts[i]);
    }

        if (outputFile != null) {

        java.io.FileWriter writer = new java.io.FileWriter(outputFile, appendOutput);
        writer.write(result.toString() + System.lineSeparator());
        writer.close();

        }
        else if (errorFile != null) {

            new PrintWriter(errorFile).close();
            System.out.println(result.toString());

        }
        else {

            System.out.println(result.toString());

        }
}
            else if (inputs.equals("pwd")) {
                System.out.println(currentDirectory);
            }     
        else if (inputs.equals("jobs")) {

            showJobs();

        }
else if (inputs.startsWith("type ")) {
    String command = inputs.substring(5);
    if(command.equals("exit") || command.equals("echo") || command.equals("type")|| command.equals("pwd") || command.equals("cd") || command.equals("jobs")) {
        System.out.println(command + " is a shell builtin");
    }
                else {
                    /* 
                    String path = System.getenv("PATH");
                    String[] directories = path.split(File.pathSeparator);
                    boolean found = false;
                    for (String dir : directories) {
                        File file = new File(dir, command);
                        if (file.exists() && file.isFile() && file.canExecute()) {
                            System.out.println(command + " is " + file.getAbsolutePath());
                            found = true;
                            break;
                        }
                    }
                
                    if (!found){
                        System.out.println(command + ": not found");
                }
                  */
                    File executable = findExecutable(command);

                    if (executable != null) {
                        System.out.println(command + " is "
                                + executable.getAbsolutePath());
                    } else {
                        System.out.println(command + ": not found");
                 }
              }
            }
         else if (inputs.startsWith("cd ")) {
    String directory = inputs.substring(3);

    File dir;

    if (directory.equals("~")) {

        dir = new File(System.getenv("HOME"));

    } else if (directory.startsWith("/")) {

        dir = new File(directory);

    } else {

        dir = new File(currentDirectory, directory);
    }

    if (dir.exists() && dir.isDirectory()) {
        currentDirectory = dir.getCanonicalPath();
    } else {
        System.out.println("cd: " + directory + ": No such file or directory");
    }
}
     else{             
            String[] parts = parseCommand(inputs);
            boolean background = false;

            if (parts.length > 0 && parts[parts.length - 1].equals("&")) {
            background = true;
}
            if (parts.length == 0) {
            continue;
}

    File executable = findExecutable(parts[0]);
    boolean hasPipe = false;

    for(String part : parts){
        if(part.equals("|")){
            hasPipe = true;
            break;
        }
    }

    if(hasPipe){

        executePipeline(parts, currentDirectory);

        continue;

    }

    if (executable != null) {

        String outputFile = null;
        int redirectIndex = -1;
        String errorFile = null;
        boolean appendOutput = false;
        boolean appendError = false;

        for (int i = 0; i < parts.length; i++) {

        if (parts[i].equals(">") || parts[i].equals("1>")) {
            redirectIndex = i;
            outputFile = parts[i + 1];
            break;
        }
         if (parts[i].equals(">>") || parts[i].equals("1>>")) {
        redirectIndex = i;
        outputFile = parts[i + 1];
        appendOutput = true;
        break;
    }

        if (parts[i].equals("2>")) {
            redirectIndex = i;
            errorFile = parts[i + 1];
            break;
        }
        if (parts[i].equals("2>>")) {
        redirectIndex = i;
        errorFile = parts[i + 1];
        appendError = true;
        break;
}
    }
        List<String> command = new ArrayList<>();

        // Use command name, not absolute path
        command.add(parts[0]);

        int end;
        if (redirectIndex != -1) {
            end = redirectIndex;
        } else if (background) {
            end = parts.length - 1;
        } else {
            end = parts.length;
        }

        for (int i = 1; i < end; i++) {
            command.add(parts[i]);
        }

        ProcessBuilder pb = new ProcessBuilder(command);

        pb.directory(new File(currentDirectory));

      if (outputFile != null) {

        if (appendOutput) {
            pb.redirectOutput(
             ProcessBuilder.Redirect.appendTo(new File(outputFile)));
        } else {
            pb.redirectOutput(new File(outputFile));
        }

        pb.redirectError(ProcessBuilder.Redirect.INHERIT);

    } else if (errorFile != null) {

    if (appendError) {

        pb.redirectError(
            ProcessBuilder.Redirect.appendTo(new File(errorFile)));

    } else {

        pb.redirectError(new File(errorFile));

    }

    pb.redirectOutput(ProcessBuilder.Redirect.INHERIT);

}   else {
          pb.inheritIO();
        }
       Process process = pb.start();
      if (background) {

        int jobNumber = getNextJobNumber();

        jobs.add(
            new Job(
                jobNumber,
                process.pid(),
                inputs,
                process
            )
        );

        System.out.println("[" + jobNumber + "] " + process.pid());

    } else {

        process.waitFor();

    }

    } else {
        System.out.println(parts[0] + ": command not found");
    }
            }
        }
            /* 
            else {
                System.out.println(inputs + ": command not found");
            }
             */

         sc.close();

    }
}
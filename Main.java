import java.io.*;

public class Main {
    public static void main(String[] args) throws Exception {
        if (args.length < 3) {
            System.err.println("Usage: java Main <mode: basic|efficient> <inputFile> <outputFile>");
            return;
        }

        String mode = args[0].toLowerCase();
        String inputFile = args[1];
        String outputFile = args[2];

        String className;
        switch (mode) {
            case "basic":
                className = "SequenceAlignmentBasic";
                break;
            case "efficient":
                className = "SequenceAlignmentEfficient";
                break;
            default:
                System.err.println("Invalid mode. Use 'basic' or 'efficient'");
                return;
        }

        ProcessBuilder pb = new ProcessBuilder("java", className, inputFile, outputFile);
        pb.inheritIO(); // to see console output
        Process process = pb.start();
        int exitCode = process.waitFor();
        System.out.println(className + " finished with exit code " + exitCode);
    }
}


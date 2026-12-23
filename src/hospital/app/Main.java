package hospital.app;

import java.util.Scanner;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);
        HospitalConsoleApp application = new HospitalConsoleApp(scanner, System.out);
        application.run();
    }
}

package com.rbma.hostel;

/**
 * Entry point of the Hostel Management System (CSE301 Part B, Team RBMA).
 * Run it from VS Code (Run above main) or with:  mvn compile exec:java
 */
public class Main {

    public static void main(String[] args) throws Exception {
        AppConfig config = AppConfig.load();
        new HostelApp(config).start();
    }
}

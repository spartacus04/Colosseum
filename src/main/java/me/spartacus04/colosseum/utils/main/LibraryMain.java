package me.spartacus04.colosseum.utils.main;

import java.awt.GraphicsEnvironment;
import javax.swing.JOptionPane;

public class LibraryMain {
    private static final String MESSAGE =
        "This is a Minecraft library, not an executable :).\n" +
        "If you want to use it, please see the documentation on how to include it in your project.";

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println(MESSAGE);
        } else {
            JOptionPane.showMessageDialog(
                null,
                MESSAGE,
                "OOPS!",
                JOptionPane.INFORMATION_MESSAGE
            );
        }
    }
}

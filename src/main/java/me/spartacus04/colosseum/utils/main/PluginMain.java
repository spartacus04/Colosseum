package me.spartacus04.colosseum.utils.main;

import java.awt.GraphicsEnvironment;
import javax.swing.JOptionPane;

public class PluginMain {
    private static final String MESSAGE =
        "This is a Minecraft plugin, not an executable :).\n" +
        "If you want to run it, please put it in your server's plugins folder and start the server.";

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

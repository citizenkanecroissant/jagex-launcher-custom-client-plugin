package better.jagexlauncher.placeholder;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/**
 * Placeholder game client for testing the launch chain without a real one ({@code mvnw package
 * -PplaceholderClient}). Shows whether the Jagex Launcher passed a login session, and its values when you ask for them:
 * whoever has those can use your login. It never stores or sends them.
 */
public final class PlaceholderClient {

    private static final String[] SESSION_VARIABLES = {
        "JX_SESSION_ID", "JX_CHARACTER_ID", "JX_DISPLAY_NAME", "JX_ACCESS_TOKEN", "JX_REFRESH_TOKEN"
    };

    private PlaceholderClient() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(PlaceholderClient::show);
    }

    private static void show() {
        boolean session = isSet("JX_SESSION_ID") || isSet("JX_ACCESS_TOKEN");
        JPanel panel = new JPanel(new GridLayout(0, 1, 0, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(20, 28, 20, 28));
        JLabel heading = new JLabel("The placeholder client started");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 18f));
        panel.add(heading);
        panel.add(new JLabel("Login session from the Jagex Launcher: " + (session ? "received" : "not received")));
        JCheckBox values = new JCheckBox("Show the values. Do not share them: they give access to your account");
        for (String name : SESSION_VARIABLES) {
            JTextField field = new JTextField(isSet(name) ? "yes" : "no", 48);
            field.setEditable(false);
            values.addActionListener(e -> {
                field.setText(!isSet(name) ? "no" : values.isSelected() ? System.getenv(name) : "yes");
                field.setCaretPosition(0);
            });
            JPanel row = new JPanel(new BorderLayout(8, 0));
            JLabel label = new JLabel(name);
            label.setPreferredSize(new Dimension(130, label.getPreferredSize().height));
            row.add(label, BorderLayout.WEST);
            row.add(field);
            panel.add(row);
        }
        panel.add(values);
        panel.add(new JLabel("Java " + System.getProperty("java.version")));
        panel.add(new JLabel("Running in " + System.getProperty("user.dir")));

        JFrame frame = new JFrame("Placeholder client - session " + (session ? "received" : "not received"));
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(panel);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static boolean isSet(String name) {
        String value = System.getenv(name);
        return value != null && !value.isEmpty();
    }
}

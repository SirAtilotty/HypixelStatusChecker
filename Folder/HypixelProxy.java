import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.URI;
import javax.swing.*;
import java.awt.*;

//Developed by Sadekx && SirAtilotty
public class HypixelProxy {

    private static final String PROXY_BASE_URL = "https://api.siratilotty.dev";

    public static void main(String[] args) {
        try {
            run();
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "Could not connect: " + e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    static void run() throws Exception {
        String pname = JOptionPane.showInputDialog("Enter player name:");
        if (pname == null || pname.isBlank()) return;
        pname = pname.trim();
        if (!pname.matches("\\w{1,16}")) {
            JOptionPane.showMessageDialog(null, "That is not a valid Minecraft username.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        HttpClient client = HttpClient.newHttpClient();


        String mojangUrl = "https://api.mojang.com/users/profiles/minecraft/" + pname;
        HttpRequest mojangRequest = HttpRequest.newBuilder()
                .uri(URI.create(mojangUrl))
                .build();
        HttpResponse<String> mojangResponse = client.send(mojangRequest, HttpResponse.BodyHandlers.ofString());

        int mojangCode = mojangResponse.statusCode();
        if (mojangCode == 404 || mojangCode == 204) {
            JOptionPane.showMessageDialog(null, "Player not found!", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (mojangCode != 200) {
            JOptionPane.showMessageDialog(null, "Mojang API error (HTTP " + mojangCode + "). Try again in a minute.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String body = mojangResponse.body().replace(" ", "");
        String uuid = body.split("\"id\":\"")[1].split("\"")[0];
        pname = body.split("\"name\":\"")[1].split("\"")[0];

        
        String statusUrl = PROXY_BASE_URL + "/status?uuid=" + uuid;
        HttpRequest statusRequest = HttpRequest.newBuilder()
                .uri(URI.create(statusUrl))
                .build();
        HttpResponse<String> statusResponse = client.send(statusRequest, HttpResponse.BodyHandlers.ofString());

        if (!statusResponse.body().contains("\"success\":true")) {
            JOptionPane.showMessageDialog(null, "Hypixel data is not available right now. Please try again later.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

       
        String playerUrl = PROXY_BASE_URL + "/player?uuid=" + uuid;
        HttpRequest playerRequest = HttpRequest.newBuilder()
                .uri(URI.create(playerUrl))
                .build();
        HttpResponse<String> playerResponse = client.send(playerRequest, HttpResponse.BodyHandlers.ofString());

      
        String rank = "No Rank"; // "ackageRank" below matches both newPackageRank and the pre-2014 packageRank
        Color rankColor = Color.GRAY;

        String playerBody = playerResponse.body();
        java.util.regex.Matcher staff = java.util.regex.Pattern
                .compile("\"rank\":\"(STAFF|ADMIN|GAME_MASTER|MODERATOR|HELPER|YOUTUBER)\"").matcher(playerBody);

        if (staff.find()) {
            switch (staff.group(1)) {
                case "STAFF":       rank = "STAFF";   rankColor = new Color(220, 0, 0); break;
                case "ADMIN":       rank = "ADMIN";   rankColor = new Color(220, 0, 0); break;
                case "YOUTUBER":    rank = "YOUTUBE"; rankColor = new Color(220, 0, 0); break;
                case "HELPER":      rank = "HELPER";  rankColor = new Color(0, 0, 200); break;
                case "GAME_MASTER": rank = "GM";      rankColor = new Color(0, 140, 0); break;
                default:            rank = "MOD";     rankColor = new Color(0, 140, 0);
            }
        } else if (playerBody.contains("\"monthlyPackageRank\":\"SUPERSTAR\"")) {
            rank = "MVP++";
            rankColor = new Color(255, 170, 0); 
        } else if (playerBody.contains("ackageRank\":\"MVP_PLUS\"")) {
            rank = "MVP+";
            rankColor = new Color(0, 200, 255); 
        } else if (playerBody.contains("ackageRank\":\"MVP\"")) {
            rank = "MVP";
            rankColor = new Color(0, 200, 255);
        } else if (playerBody.contains("ackageRank\":\"VIP_PLUS\"")) {
            rank = "VIP+";
            rankColor = new Color(0, 200, 0); 
        } else if (playerBody.contains("ackageRank\":\"VIP\"")) {
            rank = "VIP";
            rankColor = new Color(0, 200, 0);
        }

        
        String avatarUrl = "https://mc-heads.net/avatar/" + uuid + "/128";
        HttpRequest avatarRequest = HttpRequest.newBuilder()
                .uri(URI.create(avatarUrl))
                .header("User-Agent", "Mozilla/5.0")
                .build();
        HttpResponse<byte[]> avatarResponse = client.send(avatarRequest, HttpResponse.BodyHandlers.ofByteArray());
        ImageIcon avatarIcon = new ImageIcon(avatarResponse.body());

        
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel imgLabel = new JLabel(avatarIcon);
        imgLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel nameLabel = new JLabel(pname);
        nameLabel.setFont(new Font("Arial", Font.BOLD, 16));
        nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel rankLabel = new JLabel(rank);
        rankLabel.setFont(new Font("Arial", Font.BOLD, 13));
        rankLabel.setForeground(rankColor);
        rankLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel statusLabel = new JLabel();
        statusLabel.setFont(new Font("Arial", Font.BOLD, 14));
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        panel.add(Box.createVerticalStrut(8));
        panel.add(imgLabel);
        panel.add(Box.createVerticalStrut(8));
        panel.add(nameLabel);
        panel.add(Box.createVerticalStrut(3));
        panel.add(rankLabel);
        panel.add(Box.createVerticalStrut(5));
        panel.add(statusLabel);

        
        if (statusResponse.body().contains("\"online\":true")) {
            statusLabel.setText("Online");
            statusLabel.setForeground(new Color(0, 180, 0));

            if (statusResponse.body().contains("\"gameType\":")) {
                String gameType = statusResponse.body().split("\"gameType\":\"")[1].split("\"")[0];
                JLabel gameLabel = new JLabel("Game: " + gameType);
                gameLabel.setFont(new Font("Arial", Font.PLAIN, 13));
                gameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
                panel.add(Box.createVerticalStrut(5));
                panel.add(gameLabel);
            }
        } else {
            statusLabel.setText("Offline");
            statusLabel.setForeground(new Color(200, 0, 0));
        }

        JOptionPane.showMessageDialog(null, panel, "Hypixel Status", JOptionPane.PLAIN_MESSAGE);
    }
}

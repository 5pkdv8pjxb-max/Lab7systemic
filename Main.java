import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.nio.file.Files;

class Download extends Thread {
    private final String address;
    private final File file;
    private final Main window;

    Download(String address, File file, Main window) {
        this.address = address;
        this.file = file;
        this.window = window;
    }

    @Override
    public void run() {
        try {
            URI uri = URI.create(address);
            if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme()))) {
                throw new IllegalArgumentException();
            }

            URLConnection connection = uri.toURL().openConnection();
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(15000);

            // Сначала проверяем, что по ссылке действительно картинка
            BufferedImage image;
            try (InputStream input = connection.getInputStream()) {
                image = ImageIO.read(input);
            }
            if (image == null) {
                throw new IOException("По ссылке нет картинки или формат не поддерживается");
            }
            if (!ImageIO.write(image, "png", file)) {
                throw new IOException("Не удалось сохранить PNG");
            }

            // Уменьшаем только картинку для просмотра
            double scale = Math.min(460.0 / image.getWidth(), 280.0 / image.getHeight());
            Image preview = image;
            if (scale < 1) {
                preview = image.getScaledInstance(Math.max(1, (int) (image.getWidth() * scale)),
                        Math.max(1, (int) (image.getHeight() * scale)), Image.SCALE_SMOOTH);
            }
            window.finish("Сохранено: " + file.getName(), new ImageIcon(preview));
        } catch (IllegalArgumentException e) {
            window.finish("Проверьте ссылку на картинку", null);
        } catch (IOException e) {
            window.finish("Ошибка: " + e.getMessage(), null);
        }
    }
}

public class Main extends JPanel {
    private final JTextField link = new JTextField();
    private final JButton download = new JButton("Скачать");
    private final JButton fromFile = new JButton("Из файла");
    private final JLabel preview = new JLabel("Предпросмотр", SwingConstants.CENTER);
    private final JLabel status = new JLabel("Введите ссылку или выберите текстовый файл");

    public Main() {
        super(new BorderLayout(8, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        JPanel top = new JPanel(new BorderLayout(6, 6));
        top.add(new JLabel("Ссылка:"), BorderLayout.WEST);
        top.add(link, BorderLayout.CENTER);
        top.add(fromFile, BorderLayout.EAST);
        top.add(download, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        preview.setBorder(BorderFactory.createEtchedBorder());
        add(preview, BorderLayout.CENTER);
        add(status, BorderLayout.SOUTH);

        fromFile.addActionListener(e -> readLink());
        download.addActionListener(e -> startDownload());
    }

    void readLink() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileFilter(new FileNameExtensionFilter("Текстовые файлы", "txt"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        try (BufferedReader reader = Files.newBufferedReader(chooser.getSelectedFile().toPath())) {
            String line = reader.readLine();
            link.setText(line == null ? "" : line.trim());
            status.setText(link.getText().isEmpty() ? "Первая строка пустая" : "Нажмите «Скачать»");
        } catch (IOException e) {
            status.setText("Не удалось прочитать файл");
        }
    }

    void startDownload() {
        String address = link.getText().trim();
        if (address.isEmpty()) {
            status.setText("Сначала укажите ссылку");
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("picture.png"));
        chooser.setFileFilter(new FileNameExtensionFilter("Изображение PNG", "png"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".png")) {
            file = new File(file.getPath() + ".png");
        }
        if (file.exists() && JOptionPane.showConfirmDialog(this, "Заменить файл?",
                "Сохранение", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;

        download.setEnabled(false);
        fromFile.setEnabled(false);
        status.setText("Загрузка...");
        new Download(address, file, this).start();
    }

    void finish(String message, ImageIcon icon) {
        SwingUtilities.invokeLater(() -> {
            status.setText(message);
            preview.setText(icon == null ? "Предпросмотр" : "");
            preview.setIcon(icon);
            download.setEnabled(true);
            fromFile.setEnabled(true);
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Скачивание картинок");
            window.setContentPane(new Main());
            window.setSize(520, 450);
            window.setLocationRelativeTo(null);
            window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            window.setVisible(true);
        });
    }
}

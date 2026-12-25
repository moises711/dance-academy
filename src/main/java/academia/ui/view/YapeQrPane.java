package academia.ui.view;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

final class YapeQrPane extends VBox {
    private final Path archivoQr = Path.of(System.getProperty("user.home"), ".academia-ritmo", "qr-yape");
    private final ImageView imagen = new ImageView();
    private final Label estado = new Label();
    private final Button cargar = new Button("Cargar QR de Yape");

    YapeQrPane(RadioButton yape) {
        super(8);
        visibleProperty().bind(yape.selectedProperty());
        managedProperty().bind(visibleProperty());

        imagen.setFitWidth(200);
        imagen.setFitHeight(200);
        imagen.setPreserveRatio(true);
        imagen.setAccessibleText("Código QR de Yape");
        imagen.visibleProperty().bind(imagen.imageProperty().isNotNull());
        imagen.managedProperty().bind(imagen.visibleProperty());
        estado.setWrapText(true);
        estado.visibleProperty().bind(estado.textProperty().isNotEmpty());
        estado.managedProperty().bind(estado.visibleProperty());
        cargar.getStyleClass().add("btn-secondary");
        cargar.setOnAction(evento -> elegirImagen());

        getChildren().addAll(imagen, cargar, estado);
        yape.selectedProperty().addListener((obs, anterior, seleccionado) -> {
            if (seleccionado) mostrarQrGuardado();
        });
        if (yape.isSelected()) mostrarQrGuardado();
    }

    private void elegirImagen() {
        FileChooser selector = new FileChooser();
        selector.setTitle("Elegir imagen del QR de Yape");
        selector.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Imágenes PNG y JPG", "*.png", "*.jpg", "*.jpeg"));
        var archivo = selector.showOpenDialog(getScene().getWindow());
        if (archivo == null) return;

        try {
            mostrarImagen(guardarQr(archivo.toPath()));
        } catch (IOException | SecurityException e) {
            estado.setText("No se pudo guardar el QR. Selecciona una imagen PNG o JPG válida e inténtalo de nuevo.");
        }
    }

    private Image guardarQr(Path origen) throws IOException {
        Files.createDirectories(archivoQr.getParent());
        Path temporal = Files.createTempFile(archivoQr.getParent(), "qr-yape-", ".tmp");
        try {
            Files.copy(origen, temporal, StandardCopyOption.REPLACE_EXISTING);
            Image vista = leerQr(temporal);
            Files.move(temporal, archivoQr, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            return vista;
        } finally {
            Files.deleteIfExists(temporal);
        }
    }

    private void mostrarQrGuardado() {
        try {
            mostrarImagen(leerQr(archivoQr));
        } catch (NoSuchFileException e) {
            mostrarImagen(null);
            estado.setText("Carga la imagen del QR de la academia para mostrarla al cobrar.");
        } catch (IOException | SecurityException e) {
            mostrarImagen(null);
            estado.setText("No se pudo abrir el QR guardado. Carga la imagen de nuevo.");
        }
    }

    private void mostrarImagen(Image qr) {
        imagen.setImage(qr);
        cargar.setText(qr == null ? "Cargar QR de Yape" : "Cambiar QR de Yape");
        estado.setText("");
    }

    private static Image leerQr(Path archivo) throws IOException {
        try (var entrada = Files.newInputStream(archivo)) {
            Image qr = new Image(entrada, 512, 512, true, true);
            if (qr.isError()) throw new IOException("Imagen inválida", qr.getException());
            return qr;
        }
    }
}

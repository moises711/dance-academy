package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.model.Models.Instructor;
import academia.ui.service.ConsultaDocumentoService;
import academia.ui.service.DatosDemo;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.math.BigDecimal;
import java.util.List;

public class NuevoInstructorView extends VBox {

    private final ConsultaDocumentoService docService;
    private final Runnable onVolver;
    private final Runnable onGuardado;

    private TextField txtDni;
    private TextField txtTelefono;
    private TextField txtNombres;
    private TextField txtApellidos;
    private TextField txtCorreo;
    private final TextField txtTarifa = new TextField();

    public NuevoInstructorView(Runnable onVolver, Runnable onGuardado) {
        this.docService = DatosDemo.getInstancia();
        this.onVolver = onVolver;
        this.onGuardado = onGuardado;

        setSpacing(20);
        setPadding(new Insets(24));
        setMinWidth(0);
        getStyleClass().add("content-area");

        widthProperty().addListener((obs, anterior, actual) -> {
            double w = actual.doubleValue();
            if (w < 700) {
                setPadding(new Insets(14));
                setSpacing(14);
            } else if (w < 950) {
                setPadding(new Insets(20));
                setSpacing(18);
            } else {
                setPadding(new Insets(32));
                setSpacing(24);
            }
        });

        construirVista();
    }

    private void construirVista() {
        // Cabecera
        HBox cabecera = new HBox(12);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Button btnVolver = new Button("", Iconos.crear("arrow_back", 18, "-color-slate-600"));
        btnVolver.getStyleClass().addAll("button", "btn-secondary");
        btnVolver.setOnAction(e -> {
            if (onVolver != null) onVolver.run();
        });

        Label lblTitulo = new Label("Nuevo instructor");
        lblTitulo.getStyleClass().add("page-title");

        cabecera.getChildren().addAll(btnVolver, lblTitulo);

        // Tarjeta con formulario
        VBox cardForm = new VBox(28);
        cardForm.getStyleClass().add("card");
        cardForm.setPadding(new Insets(32));
        cardForm.setMaxWidth(860);

        // SECCIÓN 1: IDENTIFICACIÓN Y CONTACTO
        VBox sec1 = new VBox(16);
        Label lblSec1 = new Label("IDENTIFICACIÓN Y CONTACTO");
        lblSec1.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #1e40af; -fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");
        lblSec1.setMaxWidth(Double.MAX_VALUE);

        GridPane grid1 = new GridPane();
        grid1.setHgap(20);
        grid1.setVgap(16);
        ColumnConstraints c1 = new ColumnConstraints();
        c1.setPercentWidth(50);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setPercentWidth(50);
        grid1.getColumnConstraints().addAll(c1, c2);

        // DNI con botón Consultar DNI
        VBox fDni = new VBox(4);
        Label lDni = new Label("DNI *");
        lDni.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        HBox dniBox = new HBox(8);
        txtDni = new TextField();
        txtDni.setPromptText("8 dígitos");
        HBox.setHgrow(txtDni, Priority.ALWAYS);
        Button btnConsDni = new Button("Consultar DNI");
        btnConsDni.getStyleClass().addAll("button", "btn-primary");
        btnConsDni.setStyle("-fx-font-size: 11px; -fx-padding: 6px 12px;");
        btnConsDni.setOnAction(e -> consultarDni(btnConsDni));
        dniBox.getChildren().addAll(txtDni, btnConsDni);
        fDni.getChildren().addAll(lDni, dniBox);

        // Teléfono
        VBox fTel = new VBox(4);
        Label lTel = new Label("Teléfono *");
        lTel.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        txtTelefono = new TextField();
        txtTelefono.setPromptText("9 dígitos (Ej. 987654321)");
        txtTelefono.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*")) {
                txtTelefono.setText(newVal.replaceAll("[^\\d]", ""));
            }
            if (txtTelefono.getText().length() > 9) {
                txtTelefono.setText(txtTelefono.getText().substring(0, 9));
            }
        });
        fTel.getChildren().addAll(lTel, txtTelefono);

        // Nombres
        VBox fNom = new VBox(4);
        Label lNom = new Label("Nombres *");
        lNom.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        txtNombres = new TextField();
        txtNombres.setPromptText("Ej. Carlos Alberto");
        fNom.getChildren().addAll(lNom, txtNombres);

        // Apellidos
        VBox fApe = new VBox(4);
        Label lApe = new Label("Apellidos *");
        lApe.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        txtApellidos = new TextField();
        txtApellidos.setPromptText("Ej. Mendoza Ramos");
        fApe.getChildren().addAll(lApe, txtApellidos);

        // Correo
        VBox fCor = new VBox(4);
        Label lCor = new Label("Correo electrónico");
        lCor.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        txtCorreo = new TextField();
        txtCorreo.setPromptText("ejemplo@ritmo.pe");
        fCor.getChildren().addAll(lCor, txtCorreo);

        grid1.add(fDni, 0, 0);
        grid1.add(fTel, 1, 0);
        grid1.add(fNom, 0, 1);
        grid1.add(fApe, 1, 1);
        grid1.add(fCor, 0, 2, 2, 1);

        txtTarifa.setPromptText("Ej. 45.00");
        grid1.add(new VBox(4, new Label("Tarifa por hora (S/) *"), txtTarifa), 0, 3);
        academia.ui.ResponsiveForms.adaptar(grid1, 620, false);
        sec1.getChildren().addAll(lblSec1, grid1);

        // Footer
        Separator sepFoot = new Separator();
        HBox foot = new HBox(12);
        foot.setAlignment(Pos.CENTER_RIGHT);

        Button btnCancelar = new Button("Cancelar");
        btnCancelar.getStyleClass().addAll("button", "btn-secondary");
        btnCancelar.setOnAction(e -> {
            if (onVolver != null) onVolver.run();
        });

        Button btnGuardar = new Button("Guardar", Iconos.crear("check", 16, "white"));
        btnGuardar.getStyleClass().addAll("button", "btn-primary");
        btnGuardar.setStyle("-fx-padding: 8px 24px; -fx-font-size: 13px;");
        btnGuardar.setOnAction(e -> procesarGuardar());

        foot.getChildren().addAll(btnCancelar, btnGuardar);

        cardForm.getChildren().addAll(sec1, sepFoot, foot);
        getChildren().addAll(cabecera, cardForm);
    }

    private void consultarDni(Button btn) {
        String dni = txtDni.getText().trim();
        if (!dni.matches("\\d{8}")) {
            new Alert(Alert.AlertType.WARNING, "Ingresa un DNI válido de 8 dígitos.").showAndWait();
            return;
        }
        btn.setDisable(true);
        btn.setText("Buscando...");
        new Thread(() -> {
            try {
                var res = docService.consultarDni(dni);
                javafx.application.Platform.runLater(() -> {
                    btn.setDisable(false);
                    btn.setText("Consultar DNI");
                    if (res != null && res.encontrado()) {
                        txtNombres.setText(res.nombres());
                        txtApellidos.setText(res.apellidos());
                    } else {
                        new Alert(Alert.AlertType.WARNING, "Scrall no encontró datos para ese DNI.").showAndWait();
                    }
                });
            } catch (RuntimeException error) {
                javafx.application.Platform.runLater(() -> {
                    btn.setDisable(false);
                    btn.setText("Consultar DNI");
                    new Alert(Alert.AlertType.WARNING, error.getMessage()).showAndWait();
                });
            }
        }).start();
    }

    private void procesarGuardar() {
        String dni = txtDni.getText().trim();
        String tel = txtTelefono.getText().trim();
        String nom = txtNombres.getText().trim();
        String ape = txtApellidos.getText().trim();

        if (dni.length() != 8) {
            new Alert(Alert.AlertType.WARNING, "El DNI debe tener 8 dígitos.").showAndWait();
            return;
        }
        if (tel.length() != 9 || !tel.matches("^9\\d{8}$")) {
            new Alert(Alert.AlertType.WARNING, "El teléfono debe tener 9 dígitos y empezar con 9.").showAndWait();
            return;
        }
        if (nom.isEmpty() || ape.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "Nombres y apellidos son obligatorios.").showAndWait();
            return;
        }

        BigDecimal tarifa;
        try {
            tarifa = new BigDecimal(txtTarifa.getText().trim());
            if (tarifa.signum() <= 0 || tarifa.scale() > 2) throw new NumberFormatException();
        } catch (NumberFormatException error) {
            new Alert(Alert.AlertType.WARNING, "Ingresa una tarifa mayor que cero con hasta dos decimales.").showAndWait();
            return;
        }

        String iniciales = (nom.charAt(0) + "" + ape.charAt(0)).toUpperCase();
        Instructor nuevo = new Instructor(
                nom + " " + ape,
                iniciales,
                List.of(),
                tel,
                tarifa,
                "Activo"
        );

        DatosDemo.getInstance().guardarInstructor(nuevo, dni, txtCorreo.getText().trim());

        if (onGuardado != null) onGuardado.run();
        else if (onVolver != null) onVolver.run();
    }
}

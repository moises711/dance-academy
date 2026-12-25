package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Alumno;
import academia.ui.model.Models.Matricula;
import academia.ui.service.DatosDemo;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Screen;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class NuevaMatriculaModal extends Stage {
    private final DatosDemo datos = DatosDemo.getInstance();

    // 1. Datos del alumno
    private final TextField txtDni = new TextField();
    private final TextField txtCodigo = new TextField();
    private final TextField txtNombres = new TextField();
    private final TextField txtApellidos = new TextField();
    private final TextField txtTelefono = new TextField();
    private final TextField txtCorreo = new TextField();

    private final VBox bodyContent = new VBox(20);
    private final Label lblError = new Label();

    public NuevaMatriculaModal(Stage owner, Runnable onMatriculaCreada) {
        initOwner(owner);
        initModality(Modality.APPLICATION_MODAL);
        initStyle(StageStyle.UTILITY);
        setTitle("Nuevo alumno");

        var root = new BorderPane();
        root.getStyleClass().add("modal-card");
        root.setPrefWidth(580);

        // Header
        var title = new Label("Nuevo alumno");
        title.getStyleClass().add("card-title");

        var subtitle = new Label("Registro del alumno (el plan, horario y pagos se configuran en su perfil)");
        subtitle.setWrapText(true);
        subtitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: -color-primary;");

        // Close button removed per user request

        var header = new HBox(12, new VBox(2, title, subtitle), UIComponents.spacer());
        HBox.setHgrow(header.getChildren().getFirst(), Priority.ALWAYS);
        header.setAlignment(Pos.CENTER_LEFT);
        header.getStyleClass().add("modal-header");

        // Body
        bodyContent.getStyleClass().add("modal-body");
        bodyContent.setPadding(new Insets(24, 28, 20, 28));
        initCampos();
        construirFormulario();

        // Footer
        lblError.setStyle("-fx-text-fill: #dc2626; -fx-font-size: 12px;");
        lblError.setWrapText(true);
        lblError.managedProperty().bind(lblError.textProperty().isNotEmpty());
        lblError.visibleProperty().bind(lblError.managedProperty());

        var btnCancelar = new Button("Cancelar");
        btnCancelar.getStyleClass().add("btn-secondary");
        btnCancelar.setOnAction(e -> close());

        var btnGuardar = new Button("Guardar alumno");
        btnGuardar.getStyleClass().add("btn-primary");
        btnGuardar.setOnAction(e -> {
            if (validar()) {
                try {
                    guardarMatricula();
                } catch (RuntimeException error) {
                    lblError.setText(error.getMessage());
                    return;
                }
                if (onMatriculaCreada != null) {
                    onMatriculaCreada.run();
                }
                close();
            }
        });

        var acciones = new HBox(12, btnCancelar, btnGuardar);
        acciones.setAlignment(Pos.CENTER_RIGHT);
        var footer = new VBox(8, lblError, acciones);
        footer.getStyleClass().add("modal-footer");

        var scroll = new ScrollPane(bodyContent);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        bodyContent.setMinWidth(0);
        root.setTop(header);
        root.setCenter(scroll);
        root.setBottom(footer);

        var pantalla = Screen.getScreensForRectangle(owner.getX(), owner.getY(),
                owner.getWidth(), owner.getHeight()).stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
        var scene = new Scene(root, Math.min(720, pantalla.getWidth() - 40),
                Math.min(760, pantalla.getHeight() - 80));
        scene.getStylesheets().add(getClass().getResource("/academia/ritmo.css").toExternalForm());
        setScene(scene);
        setResizable(true);
    }

    private void initCampos() {
        txtCodigo.setEditable(false);
        txtCodigo.setText(datos.generarCodigoAlumno());
        txtCodigo.getStyleClass().add("text-input");
        txtCodigo.setStyle("-fx-background-color: #f1f5f9; -fx-font-weight: bold;");

        txtDni.getStyleClass().add("text-input");
        txtDni.setPromptText("8 dígitos");
        txtDni.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*")) {
                txtDni.setText(newVal.replaceAll("[^\\d]", ""));
            }
            if (txtDni.getText().length() > 8) {
                txtDni.setText(txtDni.getText().substring(0, 8));
            }
        });

        txtNombres.getStyleClass().add("text-input");
        txtApellidos.getStyleClass().add("text-input");
        txtTelefono.getStyleClass().add("text-input");
        txtTelefono.setPromptText("9 dígitos empezando en 9 (Ej. 984123456)");
        txtTelefono.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*")) {
                txtTelefono.setText(newVal.replaceAll("[^\\d]", ""));
            }
            if (txtTelefono.getText().length() > 9) {
                txtTelefono.setText(txtTelefono.getText().substring(0, 9));
            }
        });
        txtCorreo.getStyleClass().add("text-input");
        txtCorreo.setId("matricula-correo");
        txtCorreo.setPromptText("Ej. alumno@correo.com");
    }

    private void construirFormulario() {
        bodyContent.getChildren().clear();

        Label sec1Tit = new Label("DATOS DEL ALUMNO");
        sec1Tit.setStyle("-fx-font-size: 11px; -fx-font-weight: 800; -fx-text-fill: #475569; -fx-letter-spacing: 0.5px;");

        var btnConsultarDni = new Button("Consultar DNI");
        btnConsultarDni.getStyleClass().add("btn-secondary");
        btnConsultarDni.setOnAction(e -> {
            String dni = txtDni.getText().trim();
            if (!dni.matches("\\d{8}")) {
                lblError.setText("Ingresa un DNI válido de 8 dígitos.");
                return;
            }
            lblError.setText("");
            btnConsultarDni.setDisable(true);
            btnConsultarDni.setText("Buscando...");
            new Thread(() -> {
                try {
                    var res = datos.consultarDni(dni);
                    javafx.application.Platform.runLater(() -> {
                        btnConsultarDni.setDisable(false);
                        btnConsultarDni.setText("Consultar DNI");
                        if (res != null && res.encontrado()) {
                            txtNombres.setText(res.nombres());
                            txtApellidos.setText(res.apellidos());
                            lblError.setText("");
                        } else {
                            lblError.setText("Scrall no encontró datos para ese DNI.");
                        }
                    });
                } catch (RuntimeException error) {
                    javafx.application.Platform.runLater(() -> {
                    btnConsultarDni.setDisable(false);
                    btnConsultarDni.setText("Consultar DNI");
                        lblError.setText(error.getMessage());
                    });
                }
            }).start();
        });

        var dniBox = new HBox(8, txtDni, btnConsultarDni);
        HBox.setHgrow(txtDni, Priority.ALWAYS);

        var grid1 = new GridPane();
        grid1.setHgap(16);
        grid1.setVgap(12);

        grid1.add(new Label("DNI *"), 0, 0);
        grid1.add(dniBox, 0, 1);
        grid1.add(new Label("Código de asistencia (solo lectura)"), 1, 0);
        grid1.add(txtCodigo, 1, 1);

        grid1.add(new Label("Nombres *"), 0, 2);
        grid1.add(txtNombres, 0, 3);
        grid1.add(new Label("Apellidos *"), 1, 2);
        grid1.add(txtApellidos, 1, 3);

        grid1.add(new Label("Teléfono"), 0, 4);
        grid1.add(txtTelefono, 0, 5);
        grid1.add(new Label("Correo electrónico"), 1, 4);
        grid1.add(txtCorreo, 1, 5);

        // Mensaje orientador claro
        var infoBox = new HBox(10);
        infoBox.setAlignment(Pos.CENTER_LEFT);
        infoBox.setStyle("-fx-background-color: #eff6ff; -fx-border-color: #bfdbfe; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 12px 14px;");
        Label lblInfo = new Label("Al registrar, se creará el alumno con estado pendiente. El plan, horario y registro de pagos se asignan directamente en su perfil (Ficha del alumno / Registro de pagos).");
        lblInfo.setStyle("-fx-font-size: 11px; -fx-text-fill: #1e40af;");
        lblInfo.setWrapText(true);
        infoBox.getChildren().addAll(Iconos.of("bell", 18, "#2563eb"), lblInfo);

        academia.ui.ResponsiveForms.adaptar(grid1, 600, true);
        bodyContent.getChildren().addAll(sec1Tit, grid1, infoBox);
    }

    private boolean validar() {
        String dni = txtDni.getText().trim();
        Alumno existente = datos.buscarPorDni(dni);
        if (existente != null) {
            lblError.setText("DNI registrado a nombre de " + existente.nombreCompleto() + ". Abre su ficha y usa Renovar matrícula.");
            return false;
        }
        if (dni.length() != 8 || !dni.matches("\\d+")) {
            lblError.setText("El DNI debe tener exactamente 8 dígitos.");
            return false;
        }
        if (txtNombres.getText().trim().isEmpty() || txtApellidos.getText().trim().isEmpty()) {
            lblError.setText("Nombres y apellidos son obligatorios.");
            return false;
        }
        String tel = txtTelefono.getText().trim();
        if (!tel.isEmpty() && (!tel.matches("^9\\d{8}$"))) {
            lblError.setText("El teléfono debe tener 9 dígitos y empezar con 9.");
            return false;
        }
        String correo = txtCorreo.getText().trim();
        if (!correo.isEmpty() && !correo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            lblError.setText("Ingresa un correo válido, por ejemplo alumno@correo.com.");
            return false;
        }

        lblError.setText("");
        return true;
    }

    private void guardarMatricula() {
        String cod = txtCodigo.getText().trim();
        String dni = txtDni.getText().trim();
        String nom = txtNombres.getText().trim();
        String ape = txtApellidos.getText().trim();
        String tel = txtTelefono.getText().trim();
        String cor = txtCorreo.getText().trim();
        Alumno alumno = new Alumno(cod, dni, nom, ape, tel, cor, null, "Activo");

        LocalDate hoy = LocalDate.now();
        // Matrícula inicial abierta para configurar en el perfil
        Matricula m = new Matricula(
                cod,
                nom + " " + ape,
                dni,
                "Sin plan",
                "Sin plan asignado",
                List.of(),
                hoy,
                hoy.plusMonths(1),
                BigDecimal.ZERO,
                BigDecimal.ZERO,
                "Activa",
                ""
        );
        datos.registrarAlumnoConMatricula(alumno, m);
    }
}

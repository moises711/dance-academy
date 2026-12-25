package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.*;
import academia.ui.service.ClaseService;
import academia.ui.service.DatosDemo;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

public class DetalleClaseView extends VBox {

    private final ClaseService claseService;
    private final ClaseProgramada clase;
    private final Runnable onVolver;
    private final Runnable onEditar;

    public DetalleClaseView(ClaseProgramada clase, Runnable onVolver, Runnable onEditar) {
        this.claseService = DatosDemo.getInstancia();
        this.clase = clase != null ? clase : claseService.getClases().get(0);
        this.onVolver = onVolver;
        this.onEditar = onEditar;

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
        academia.ui.ResponsiveToolbar cabecera = new academia.ui.ResponsiveToolbar(12);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Button btnVolver = new Button("", Iconos.crear("arrow_back", 18, "-color-slate-600"));
        btnVolver.getStyleClass().addAll("button", "btn-secondary");
        btnVolver.setOnAction(e -> {
            if (onVolver != null) onVolver.run();
        });

        VBox tituloBox = new VBox(2);
        Label lblTitulo = new Label("Detalle de clase");
        lblTitulo.getStyleClass().add("page-title");
        Label lblSubtitulo = new Label("Gestión de cupos y alumnos inscritos");
        lblSubtitulo.getStyleClass().add("page-subtitle");
        tituloBox.getChildren().addAll(lblTitulo, lblSubtitulo);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button btnEliminar = new Button("Eliminar", Iconos.crear("delete", 16, "#dc2626"));
        btnEliminar.setStyle("-fx-background-color: white; -fx-text-fill: #dc2626; -fx-border-color: #fecaca; -fx-border-radius: 8px; -fx-font-weight: 600; -fx-font-size: 12px; -fx-padding: 8px 16px; -fx-cursor: hand;");
        btnEliminar.setOnAction(e -> confirmarEliminar());

        Button btnEditar = new Button("Editar", Iconos.crear("edit", 16, "white"));
        btnEditar.getStyleClass().addAll("button", "btn-primary");
        btnEditar.setStyle("-fx-font-size: 12px; -fx-padding: 8px 16px;");
        btnEditar.setOnAction(e -> {
            if (onEditar != null) onEditar.run();
        });

        cabecera.getChildren().addAll(btnVolver, tituloBox, spacer, btnEliminar, btnEditar);

        // Ficha resumen de la clase
        // 1. Disciplina
        HBox colDisc = new HBox(12);
        colDisc.setAlignment(Pos.CENTER_LEFT);
        colDisc.setMinWidth(0);
        StackPane iconBox = new StackPane(Iconos.crear("sports_gymnastics", 24, UIComponents.getColorDisciplina(clase.disciplina())));
        iconBox.setStyle(String.format("-fx-background-color: %s; -fx-background-radius: 12px; -fx-pref-width: 48px; -fx-pref-height: 48px;", UIComponents.getBgColorDisciplina(clase.disciplina())));
        VBox textDisc = new VBox(2);
        Label lblTagD = new Label("DISCIPLINA");
        lblTagD.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #94a3b8;");
        Label lblValD = new Label(clase.disciplina());
        lblValD.setStyle(String.format("-fx-font-size: 18px; -fx-font-weight: 700; -fx-text-fill: %s;", UIComponents.getColorDisciplina(clase.disciplina())));
        textDisc.getChildren().addAll(lblTagD, lblValD);
        colDisc.getChildren().addAll(iconBox, textDisc);

        // 2. Instructor
        VBox colInst = new VBox(4);
        colInst.setMinWidth(0);
        Label lblTagI = new Label("INSTRUCTOR");
        lblTagI.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #94a3b8;");
        Label lblValI = new Label(clase.instructor());
        lblValI.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Label lblTarifa = new Label("Tarifa: S/ 45.00/h");
        lblTarifa.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        colInst.getChildren().addAll(lblTagI, lblValI, lblTarifa);

        // 3. Horario
        VBox colHora = new VBox(4);
        colHora.setMinWidth(0);
        Label lblTagH = new Label("HORARIO");
        lblTagH.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #94a3b8;");
        Label lblValH = new Label(clase.horaInicio() + " – " + clase.horaFin());
        lblValH.setStyle("-fx-font-size: 15px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Label lblDias = new Label(String.join(", ", clase.dias()));
        lblDias.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        colHora.getChildren().addAll(lblTagH, lblValH, lblDias);

        // 4. Cupo
        VBox colCupo = new VBox(4);
        colCupo.setMinWidth(0);
        Label lblTagC = new Label("OCUPACIÓN DE CUPO");
        lblTagC.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #94a3b8;");
        int libres = Math.max(0, clase.cupoMaximo() - clase.cupoOcupado());
        HBox cupoValBox = new HBox(8);
        cupoValBox.setAlignment(Pos.BASELINE_LEFT);
        Label lblOcupados = new Label(clase.cupoOcupado() + "/" + clase.cupoMaximo());
        lblOcupados.setStyle("-fx-font-size: 20px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Label lblLibres = new Label(libres + " libres");
        lblLibres.setStyle("-fx-background-color: #ecfdf5; -fx-text-fill: #16a34a; -fx-background-radius: 9999px; -fx-padding: 2px 8px; -fx-font-size: 11px; -fx-font-weight: 700;");
        cupoValBox.getChildren().addAll(lblOcupados, lblLibres);
        colCupo.getChildren().addAll(lblTagC, cupoValBox);

        VBox tarjetaResumen = new VBox(new academia.ui.ResponsiveRow(16, 170, colDisc, colInst, colHora, colCupo));
        tarjetaResumen.getStyleClass().add("card");
        tarjetaResumen.setPadding(new Insets(20));

        // Tabla de alumnos inscritos
        VBox cardTabla = new VBox(0);
        cardTabla.getStyleClass().add("card");
        VBox.setVgrow(cardTabla, Priority.ALWAYS);

        HBox tablaHeader = new HBox();
        tablaHeader.setAlignment(Pos.CENTER_LEFT);
        tablaHeader.setPadding(new Insets(16, 20, 16, 20));
        tablaHeader.setStyle("-fx-border-color: transparent transparent #e2e8f0 transparent;");
        Label lblTablaTitulo = new Label("Alumnos inscritos (" + clase.cupoOcupado() + ")");
        lblTablaTitulo.getStyleClass().add("card-title");
        Region spT = new Region();
        HBox.setHgrow(spT, Priority.ALWAYS);
        Label lblSubT = new Label("Asistencia registrada en módulo de Asistencias");
        lblSubT.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        tablaHeader.getChildren().addAll(lblTablaTitulo, spT, lblSubT);

        TableView<AlumnoInscritoRow> tableView = new TableView<>();
        tableView.getStyleClass().add("ritmo-table");
        tableView.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(tableView, Priority.ALWAYS);

        TableColumn<AlumnoInscritoRow, String> colCodigo = new TableColumn<>("CÓDIGO");
        colCodigo.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().codigo));
        colCodigo.setPrefWidth(90);

        TableColumn<AlumnoInscritoRow, String> colAlumno = new TableColumn<>("ALUMNO");
        colAlumno.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().nombre));
        colAlumno.setPrefWidth(240);

        TableColumn<AlumnoInscritoRow, String> colPlan = new TableColumn<>("PLAN");
        colPlan.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().plan));
        colPlan.setPrefWidth(160);

        TableColumn<AlumnoInscritoRow, String> colEstado = new TableColumn<>("ESTADO DE MATRÍCULA");
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().estado));
        colEstado.setPrefWidth(160);
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    setGraphic(UIComponents.crearBadgeEstado(item));
                }
            }
        });

        tableView.getColumns().addAll(colCodigo, colAlumno, colPlan, colEstado);

        ObservableList<AlumnoInscritoRow> filas = FXCollections.observableArrayList();
        tableView.setItems(filas);
        Label lblVacio = new Label("No hay alumnos inscritos en esta clase");
        lblVacio.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 13px;");
        tableView.setPlaceholder(lblVacio);

        cardTabla.getChildren().addAll(tablaHeader, tableView);

        getChildren().addAll(cabecera, tarjetaResumen, cardTabla);
    }

    private void confirmarEliminar() {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmar eliminación");
        alert.setHeaderText("¿Eliminar la clase de " + clase.disciplina() + "?");
        alert.setContentText("Esta acción cancelará la programación semanal de esta clase. Los alumnos inscritos serán notificados.");
        alert.showAndWait().ifPresent(res -> {
            if (res == ButtonType.OK) {
                claseService.eliminar(clase);
                if (onVolver != null) onVolver.run();
            }
        });
    }

    public record AlumnoInscritoRow(String codigo, String nombre, String plan, String estado) {}
}

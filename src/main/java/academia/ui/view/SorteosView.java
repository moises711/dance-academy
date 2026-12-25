package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.HistorialSorteo;
import academia.ui.model.Models.ParticipanteSorteo;
import academia.ui.service.DatosDemo;
import academia.ui.service.SorteoService;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.Duration;

import java.time.LocalDate;
import java.util.List;
import java.util.Random;

public class SorteosView extends VBox {

    private final SorteoService sorteoService;

    private TableView<ParticipanteSorteo> tblParticipantes;
    private ObservableList<ParticipanteSorteo> listaParticipantes;

    private Button btnSortear;

    private Label lblGanadorNombre;
    private Label lblGanadorCodigo;

    private TableView<HistorialSorteo> tblHistorial;
    private ObservableList<HistorialSorteo> listaHistorial;

    public SorteosView() {
        this.sorteoService = DatosDemo.getInstancia();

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
                setSpacing(28);
            }
        });

        construirVista();
    }

    private void construirVista() {
        // Cabecera
        VBox titBox = new VBox(2);
        Label lblTit = new Label("Sorteos");
        lblTit.getStyleClass().add("page-title");
        Label lblSub = new Label("Fidelización e incentivos para la comunidad New Dance");
        lblSub.getStyleClass().add("page-subtitle");
        titBox.getChildren().addAll(lblTit, lblSub);

        // Fila Superior (Participantes a la izquierda, Configuración y Ganador a la derecha)
        academia.ui.ResponsiveRow filaSup = new academia.ui.ResponsiveRow(28, 430).ultimoAncho(420);
        filaSup.setAlignment(Pos.TOP_LEFT);

        // 1. Participantes (col 7/12)
        VBox cardPart = new VBox(0);
        cardPart.getStyleClass().add("card");
        HBox.setHgrow(cardPart, Priority.ALWAYS);

        academia.ui.ResponsiveToolbar headPart = new academia.ui.ResponsiveToolbar(8);
        headPart.setAlignment(Pos.CENTER_LEFT);
        headPart.setPadding(new Insets(16, 20, 16, 20));
        headPart.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent;");

        Label lblPartTit = new Label("Participantes", Iconos.crear("groups", 18, "-color-primary"));
        lblPartTit.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Region spPart = new Region();
        HBox.setHgrow(spPart, Priority.ALWAYS);

        Button btnCargar = new Button("Cargar alumnos matriculados", Iconos.crear("sync", 14, "-color-slate-600"));
        btnCargar.getStyleClass().addAll("button", "btn-secondary");
        btnCargar.setStyle("-fx-font-size: 11px; -fx-padding: 6px 12px;");
        btnCargar.setOnAction(e -> {
            listaParticipantes.setAll(sorteoService.getParticipantes());
        });

        headPart.getChildren().addAll(lblPartTit, spPart, btnCargar);

        tblParticipantes = new TableView<>();
        tblParticipantes.getStyleClass().add("ritmo-table");
        tblParticipantes.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblParticipantes.setPrefHeight(340);

        TableColumn<ParticipanteSorteo, String> colAlu = new TableColumn<>("ALUMNO");
        colAlu.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().alumnoNombre()));
        colAlu.setPrefWidth(220);

        TableColumn<ParticipanteSorteo, String> colAnt = new TableColumn<>("ANTIGÜEDAD");
        colAnt.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().mesesAntiguedad() + " meses"));
        colAnt.setPrefWidth(120);

        TableColumn<ParticipanteSorteo, Void> colCond = new TableColumn<>("CONDICIÓN");
        colCond.setPrefWidth(140);
        colCond.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= listaParticipantes.size()) {
                    setGraphic(null);
                } else {
                    ParticipanteSorteo p = listaParticipantes.get(getIndex());
                    if (p.elegible()) {
                        HBox badge = new HBox(4);
                        badge.setAlignment(Pos.CENTER_LEFT);
                        badge.setStyle("-fx-background-color: #dcfce7; -fx-background-radius: 9999px; -fx-padding: 3px 10px;");
                        Label txt = new Label("Elegible");
                        txt.setStyle("-fx-text-fill: #16a34a; -fx-font-weight: 700; -fx-font-size: 11px;");
                        badge.getChildren().addAll(Iconos.crear("check", 13, "#16a34a"), txt);
                        setGraphic(badge);
                    } else {
                        Label badge = new Label("No elegible (<3 m.)");
                        badge.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #94a3b8; -fx-background-radius: 9999px; -fx-padding: 3px 10px; -fx-font-weight: 600; -fx-font-size: 11px;");
                        setGraphic(badge);
                    }
                    setAlignment(Pos.CENTER_RIGHT);
                }
            }
        });

        tblParticipantes.getColumns().addAll(colAlu, colAnt, colCond);

        listaParticipantes = FXCollections.observableArrayList(sorteoService.getParticipantes());
        tblParticipantes.setItems(listaParticipantes);

        cardPart.getChildren().addAll(headPart, tblParticipantes);

        // 2. Columna Derecha (Configuración del premio + Ganador) (col 5/12)
        VBox colDer = new VBox(20);
        colDer.setMinWidth(0);
        colDer.setPrefWidth(380);
        colDer.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(colDer, Priority.ALWAYS);

        // Tarjeta Sorteo de fidelización
        VBox cardPremio = new VBox(16);
        cardPremio.getStyleClass().add("card");
        cardPremio.setPadding(new Insets(24));

        Label lblPremTit = new Label("Sorteo de fidelización", Iconos.crear("gift", 18, "#d97706"));
        lblPremTit.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a; -fx-border-color: transparent transparent #e2e8f0 transparent; -fx-border-width: 0 0 1px 0; -fx-padding: 0 0 8px 0;");
        lblPremTit.setMaxWidth(Double.MAX_VALUE);

        Label lblIndicacion = new Label("Selecciona de forma aleatoria a un alumno ganador entre los participantes activos que cuenten con 3 o más meses de antigüedad.");
        lblIndicacion.setWrapText(true);
        lblIndicacion.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");

        btnSortear = new Button("Sortear ganador", Iconos.crear("dice", 20, "white"));
        btnSortear.setMaxWidth(Double.MAX_VALUE);
        btnSortear.setStyle(
                "-fx-background-color: linear-gradient(to right, #2563eb, #4f46e5); " +
                "-fx-text-fill: white; -fx-font-size: 15px; -fx-font-weight: 800; -fx-padding: 12px; " +
                "-fx-background-radius: 10px; -fx-cursor: hand;"
        );
        btnSortear.setOnAction(e -> ejecutarAnimacionSorteo());

        cardPremio.getChildren().addAll(lblPremTit, lblIndicacion, btnSortear);

        // Tarjeta destacada con el ganador
        StackPane cardGanadorBorder = new StackPane();
        cardGanadorBorder.setStyle(
                "-fx-background-color: linear-gradient(to bottom right, #f59e0b, #fbbf24, #fde047); " +
                "-fx-background-radius: 16px; -fx-padding: 2px;"
        );

        VBox cardGanadorInterior = new VBox(12);
        cardGanadorInterior.setAlignment(Pos.CENTER);
        cardGanadorInterior.setStyle("-fx-background-color: white; -fx-background-radius: 14px; -fx-padding: 24px;");

        HBox tagG = new HBox(6, Iconos.crear("trophy", 14, "#b45309"), new Label("GANADOR DEL SORTEO"));
        tagG.setAlignment(Pos.CENTER);
        tagG.setStyle("-fx-background-color: #fef3c7; -fx-padding: 4px 12px; -fx-background-radius: 9999px;");
        ((Label) tagG.getChildren().get(1)).setStyle("-fx-font-size: 10px; -fx-font-weight: 800; -fx-text-fill: #92400e;");

        lblGanadorNombre = new Label("Sin sorteo realizado");
        lblGanadorNombre.setStyle("-fx-font-size: 20px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        lblGanadorCodigo = new Label("");
        lblGanadorCodigo.setStyle("-fx-font-size: 12px; -fx-font-weight: 700; -fx-text-fill: #1d4ed8;");

        cardGanadorInterior.getChildren().addAll(tagG, lblGanadorNombre, lblGanadorCodigo);
        cardGanadorBorder.getChildren().add(cardGanadorInterior);

        colDer.getChildren().addAll(cardPremio, cardGanadorBorder);
        filaSup.getChildren().addAll(cardPart, colDer);

        // Fila Inferior: Historial de sorteos
        VBox cardHist = new VBox(0);
        cardHist.getStyleClass().add("card");

        HBox headHist = new HBox(8);
        headHist.setAlignment(Pos.CENTER_LEFT);
        headHist.setPadding(new Insets(16, 20, 16, 20));
        headHist.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent;");

        Label lblHistTit = new Label("Historial de sorteos");
        lblHistTit.setStyle("-fx-font-size: 14px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Region spHist = new Region();
        HBox.setHgrow(spHist, Priority.ALWAYS);
        Label lblHistSub = new Label("Últimas ediciones realizadas");
        lblHistSub.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        headHist.getChildren().addAll(lblHistTit, spHist, lblHistSub);

        tblHistorial = new TableView<>();
        tblHistorial.getStyleClass().add("ritmo-table");
        tblHistorial.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tblHistorial.setPrefHeight(180);

        TableColumn<HistorialSorteo, String> colFecH = new TableColumn<>("FECHA");
        colFecH.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatDate(d.getValue().fecha())));
        colFecH.setPrefWidth(120);

        TableColumn<HistorialSorteo, String> colGanH = new TableColumn<>("GANADOR");
        colGanH.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().ganador()));
        colGanH.setPrefWidth(220);

        TableColumn<HistorialSorteo, String> colPreH = new TableColumn<>("PREMIO ENTREGADO");
        colPreH.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().premioEntregado()));
        colPreH.setPrefWidth(300);

        TableColumn<HistorialSorteo, String> colEstH = new TableColumn<>("ESTADO");
        colEstH.setCellValueFactory(d -> new SimpleStringProperty(d.getValue().estado()));
        colEstH.setPrefWidth(140);
        colEstH.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(item);
                    if ("Pendiente entrega".equalsIgnoreCase(item)) {
                        badge.setStyle("-fx-background-color: #fef3c7; -fx-text-fill: #d97706; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                    } else {
                        badge.setStyle("-fx-background-color: #dcfce7; -fx-text-fill: #16a34a; -fx-font-size: 11px; -fx-font-weight: 700; -fx-padding: 3px 8px; -fx-background-radius: 4px;");
                    }
                    setGraphic(badge);
                    setAlignment(Pos.CENTER_RIGHT);
                }
            }
        });

        tblHistorial.getColumns().addAll(colFecH, colGanH, colPreH, colEstH);

        listaHistorial = FXCollections.observableArrayList(sorteoService.getHistorial());
        tblHistorial.setItems(listaHistorial);

        cardHist.getChildren().addAll(headHist, tblHistorial);

        getChildren().addAll(titBox, filaSup, cardHist);
    }

    private void ejecutarAnimacionSorteo() {
        List<ParticipanteSorteo> elegibles = listaParticipantes.stream().filter(ParticipanteSorteo::elegible).toList();
        if (elegibles.isEmpty()) {
            new Alert(Alert.AlertType.WARNING, "No hay participantes elegibles.").showAndWait();
            return;
        }

        btnSortear.setDisable(true);
        Random rnd = new Random();

        // Ciclar nombres rápidamente por 1.5 segundos
        Timeline anim = new Timeline();
        for (int i = 0; i < 15; i++) {
            int finalI = i;
            anim.getKeyFrames().add(new KeyFrame(Duration.millis(i * 100), e -> {
                ParticipanteSorteo temp = elegibles.get(rnd.nextInt(elegibles.size()));
                lblGanadorNombre.setText(temp.alumnoNombre());
                lblGanadorCodigo.setText("CÓDIGO DE ALUMNO: " + temp.codigo());
            }));
        }

        anim.setOnFinished(e -> {
            btnSortear.setDisable(false);
            String desc = "Premio de fidelización";

            ParticipanteSorteo ganador = sorteoService.sortear("Beneficio", desc);
            lblGanadorNombre.setText(ganador.alumnoNombre());
            lblGanadorCodigo.setText("CÓDIGO DE ALUMNO: " + ganador.codigo());

            listaHistorial.add(0, new HistorialSorteo(
                    LocalDate.now(),
                    ganador.alumnoNombre(),
                    desc,
                    "Pendiente entrega"
            ));
            tblHistorial.refresh();
        });

        anim.play();
    }
}

package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Matricula;
import academia.ui.service.DatosDemo;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import java.time.LocalDate;

public final class CongelarMatriculaView extends VBox {

    private final DatosDemo datos = DatosDemo.getInstance();

    // Controles de congelación
    private DatePicker dpFecha;
    private Spinner<Integer> spCantidad;
    private ComboBox<String> cbUnidad;
    private TextField txtMotivo;
    private Label lblNuevoFin;
    private Label lblDiferido;

    private final Matricula matricula;
    private final Runnable onBack;

    public CongelarMatriculaView(Matricula matricula, Runnable onBack) {
        this.matricula = matricula;
        this.onBack = onBack;
        setSpacing(0);
        setPadding(new Insets(24));
        setMinWidth(0);
        getStyleClass().add("content-area");

        widthProperty().addListener((obs, anterior, actual) -> {
            double w = actual.doubleValue();
            if (w < 700) {
                setPadding(new Insets(14));
            } else if (w < 950) {
                setPadding(new Insets(20));
            } else {
                setPadding(new Insets(32));
            }
        });

        construirVista();
    }

    private void construirVista() {
        // ── Cabecera ───────────────────────────────────────────────────────
        Button backBtn = new Button("", Iconos.of("arrow_back", 18, "#64748b"));
        backBtn.setStyle("-fx-background-color: #f1f5f9; -fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 6px 10px; -fx-cursor: hand;");
        backBtn.setOnAction(e -> onBack.run());

        VBox titleBox = new VBox(2);
        Label lblTitulo = new Label("Congelar matrícula");
        lblTitulo.getStyleClass().add("page-title");
        Label lblSub = new Label("Exclusivo para planes mensuales vigentes");
        lblSub.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b;");
        titleBox.getChildren().addAll(lblTitulo, lblSub);

        Region spacerH = new Region();
        HBox.setHgrow(spacerH, Priority.ALWAYS);

        // Chip "Plan por meses"
        Label lblChipPlan = new Label("⬤  Plan por meses");
        lblChipPlan.setStyle("-fx-background-color: #eff6ff; -fx-text-fill: #1d4ed8; " +
                "-fx-font-size: 11px; -fx-font-weight: 700; -fx-background-radius: 20px; -fx-padding: 4px 12px;");

        HBox header = new HBox(14, backBtn, titleBox, spacerH, lblChipPlan);
        header.setAlignment(Pos.CENTER_LEFT);

        // ── Contenido: 2 columnas ──────────────────────────────────────────
        academia.ui.ResponsiveRow contentRow = new academia.ui.ResponsiveRow(24, 390).primerAncho(360);
        contentRow.setPadding(new Insets(24, 0, 0, 0));
        VBox.setVgrow(contentRow, Priority.ALWAYS);

        // ── Columna izquierda: Resumen ─────────────────────────────────────
        VBox cardLeft = new VBox(0);
        cardLeft.getStyleClass().add("card");
        cardLeft.setMinWidth(0);
        cardLeft.setPrefWidth(360);
        cardLeft.setMaxWidth(Double.MAX_VALUE);

        // Header de tarjeta
        HBox cardHeader = new HBox();
        cardHeader.setPadding(new Insets(16, 20, 14, 20));
        cardHeader.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent;");
        Label lblMatTitulo = new Label("MATRÍCULA #" + matricula.codigo());
        lblMatTitulo.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #64748b;");
        cardHeader.getChildren().add(lblMatTitulo);

        VBox cardBody = new VBox(0);
        cardBody.setPadding(new Insets(0, 20, 20, 20));

        // Nombre del alumno grande
        Label lblNombreAlumno = new Label(matricula.alumnoNombre());
        lblNombreAlumno.setStyle("-fx-font-size: 18px; -fx-font-weight: 700; -fx-text-fill: #0f172a; -fx-padding: 16px 0 2px 0;");
        Label lblDni = new Label("DNI: " + matricula.alumnoDni());
        lblDni.setStyle("-fx-font-size: 12px; -fx-text-fill: #64748b; -fx-padding: 0 0 16px 0;");

        Separator sep1 = new Separator();
        sep1.setStyle("-fx-background-color: #f1f5f9;");

        // Campos de resumen
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(0);
        grid.setPadding(new Insets(14, 0, 0, 0));

        // Plan
        grid.add(campoLabel("Plan"), 0, 0);
        HBox planBox = new HBox(6);
        planBox.setAlignment(Pos.CENTER_LEFT);
        Label lblPlanVal = new Label(matricula.planDetalle());
        lblPlanVal.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #1d4ed8;");
        planBox.getChildren().add(lblPlanVal);
        grid.add(planBox, 1, 0);

        // Instructor
        grid.add(campoLabel("Instructor"), 0, 1);
        HBox instBox = new HBox(6);
        instBox.setAlignment(Pos.CENTER_LEFT);
        instBox.setPadding(new Insets(8, 0, 8, 0));
        String iniciales = matricula.instructorIniciales();
        Label avatar = new Label(iniciales);
        avatar.setStyle("-fx-background-color: #ffedd5; -fx-text-fill: #ea580c; " +
                "-fx-font-size: 10px; -fx-font-weight: 700; -fx-background-radius: 9999px; " +
                "-fx-min-width: 24px; -fx-min-height: 24px; -fx-alignment: center; -fx-padding: 2px 4px;");
        Label lblInstNom = new Label(matricula.instructor());
        lblInstNom.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #334155;");
        instBox.getChildren().addAll(avatar, lblInstNom);
        grid.add(instBox, 1, 1);

        // Disciplinas (chips)
        grid.add(campoLabel("Disciplinas inscritas"), 0, 2);
        HBox disciplinas = new HBox(6);
        disciplinas.setPadding(new Insets(8, 0, 8, 0));
        for (String d : matricula.disciplinas()) {
            Label chip = new Label(d);
            chip.setStyle(String.format(
                "-fx-background-color: %s; -fx-text-fill: %s; " +
                "-fx-font-size: 10px; -fx-font-weight: 700; -fx-background-radius: 6px; -fx-padding: 3px 8px;",
                UIComponents.getBgColorDisciplina(d), UIComponents.getColorDisciplina(d)));
            disciplinas.getChildren().add(chip);
        }
        grid.add(disciplinas, 1, 2);

        // Separador
        Separator sep2 = new Separator();
        sep2.setStyle("-fx-background-color: #f1f5f9;");
        sep2.setPadding(new Insets(4, 0, 4, 0));
        grid.add(sep2, 0, 3, 2, 1);

        // Fecha de inicio
        grid.add(campoLabel("Fecha de inicio"), 0, 4);
        grid.add(campoValor(UIComponents.formatDate(matricula.fechaInicio())), 1, 4);

        // Fecha fin actual
        grid.add(campoLabel("Fecha de fin actual"), 0, 5);
        grid.add(campoValor(UIComponents.formatDate(matricula.fechaFin())), 1, 5);

        // Saldo
        grid.add(campoLabel("Saldo pendiente"), 0, 6);
        Label lblSaldoVal = new Label(UIComponents.formatMoney(matricula.saldoPendiente()));
        lblSaldoVal.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #16a34a; -fx-padding: 8px 0;");
        grid.add(lblSaldoVal, 1, 6);

        // Estado actual
        grid.add(campoLabel("Estado actual"), 0, 7);
        HBox estadoBox = new HBox(UIComponents.statusBadge(matricula.estado()));
        estadoBox.setPadding(new Insets(8, 0, 0, 0));
        grid.add(estadoBox, 1, 7);

        cardBody.getChildren().addAll(lblNombreAlumno, lblDni, sep1, grid);
        cardLeft.getChildren().addAll(cardHeader, cardBody);

        // ── Columna derecha: Gestionar congelación ─────────────────────────
        VBox cardRight = new VBox(0);
        cardRight.getStyleClass().add("card");
        HBox.setHgrow(cardRight, Priority.ALWAYS);

        // Header
        HBox rightHeader = new HBox();
        rightHeader.setPadding(new Insets(16, 20, 14, 20));
        rightHeader.setAlignment(Pos.CENTER_LEFT);
        rightHeader.setStyle("-fx-background-color: #f8fafc; -fx-border-color: transparent transparent #e2e8f0 transparent;");
        Label lblGestionar = new Label("Gestionar congelación");
        lblGestionar.setStyle("-fx-font-size: 13px; -fx-font-weight: 700; -fx-text-fill: #0f172a;");
        Region spRH = new Region();
        HBox.setHgrow(spRH, Priority.ALWAYS);
        Label lblAfecta = new Label("Afecta cálculo de vencimiento");
        lblAfecta.setStyle("-fx-font-size: 10px; -fx-text-fill: #64748b;");
        rightHeader.getChildren().addAll(Iconos.of("lock", 15, "#0284c7"), lblGestionar, spRH, lblAfecta);

        VBox rightBody = new VBox(20);
        rightBody.setPadding(new Insets(24, 24, 24, 24));

        // Fecha de congelación
        VBox fFecha = new VBox(6);
        Label lFecha = new Label("Fecha de congelación");
        lFecha.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        dpFecha = new DatePicker(LocalDate.now());
        dpFecha.setMaxWidth(Double.MAX_VALUE);
        dpFecha.setStyle("-fx-font-size: 13px;");
        fFecha.getChildren().addAll(lFecha, dpFecha);

        // ── TIEMPO DE CONGELACIÓN (cantidad + unidad) ──────────────────────
        VBox fTiempo = new VBox(6);
        Label lTiempo = new Label("Tiempo de congelación");
        lTiempo.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");

        HBox tiempoRow = new HBox(10);
        tiempoRow.setAlignment(Pos.CENTER_LEFT);

        // Spinner de cantidad
        spCantidad = new Spinner<>(1, 90, 1);
        spCantidad.setEditable(true);
        spCantidad.setPrefWidth(90);
        spCantidad.setStyle("-fx-font-size: 14px; -fx-font-weight: 700;");

        // ComboBox de unidad
        cbUnidad = new ComboBox<>();
        cbUnidad.getItems().addAll("días", "semanas", "meses");
        cbUnidad.setValue("meses");
        cbUnidad.setStyle("-fx-font-size: 13px;");
        cbUnidad.setPrefWidth(110);

        // Ajustar rango del spinner según la unidad seleccionada
        cbUnidad.valueProperty().addListener((obs, old, unidad) -> {
            int max = switch (unidad) {
                case "días" -> 90;
                case "semanas" -> 12;
                case "meses" -> 3;
                default -> 90;
            };
            spCantidad.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(1, max, 1));
            recalcularFin();
        });
        spCantidad.valueProperty().addListener((obs, old, val) -> recalcularFin());
        dpFecha.valueProperty().addListener((obs, old, val) -> recalcularFin());

        tiempoRow.getChildren().addAll(spCantidad, cbUnidad);

        // Texto de ayuda
        Label lblAyuda = new Label("Máx: 3 meses • 12 semanas • 90 días por reglamento");
        lblAyuda.setStyle("-fx-font-size: 10px; -fx-text-fill: #94a3b8;");
        fTiempo.getChildren().addAll(lTiempo, tiempoRow, lblAyuda);

        // Motivo
        VBox fMotivo = new VBox(6);
        Label lMotivo = new Label("Motivo");
        lMotivo.setStyle("-fx-font-size: 11px; -fx-font-weight: 600; -fx-text-fill: #475569;");
        txtMotivo = new TextField("Viaje de trabajo a provincia");
        txtMotivo.setStyle("-fx-font-size: 12px;");
        fMotivo.getChildren().addAll(lMotivo, txtMotivo);

        // ── Tarjeta Nueva Fecha de Fin ─────────────────────────────────────
        VBox cardFin = new VBox(6);
        cardFin.setStyle("-fx-background-color: #eff6ff; -fx-background-radius: 12px; " +
                "-fx-border-color: #bfdbfe; -fx-border-radius: 12px; -fx-padding: 16px 20px;");

        HBox finHeader = new HBox(8);
        finHeader.setAlignment(Pos.CENTER_LEFT);
        Label lblFinTitulo = new Label("FECHA DE FIN SI VUELVE EL DÍA PREVISTO");
        lblFinTitulo.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #1e40af;");
        Region spFH = new Region();
        HBox.setHgrow(spFH, Priority.ALWAYS);
        lblDiferido = new Label("+1 mes diferido");
        lblDiferido.setStyle("-fx-font-size: 10px; -fx-font-weight: 600; -fx-text-fill: #0284c7;");
        finHeader.getChildren().addAll(lblFinTitulo, spFH, lblDiferido);

        lblNuevoFin = new Label(UIComponents.formatDate(matricula.fechaFin().plusMonths(1)));
        lblNuevoFin.setStyle("-fx-font-size: 26px; -fx-font-weight: 700; -fx-text-fill: #1d4ed8;");

        cardFin.getChildren().addAll(finHeader, lblNuevoFin);

        // ── Botones de acción ─────────────────────────────────────────────
        HBox btnBox = new HBox(12);
        btnBox.setAlignment(Pos.CENTER_RIGHT);

        Button btnRetomar = new Button("▶  Retomar matrícula");
        btnRetomar.setStyle("-fx-background-color: #f1f5f9; -fx-text-fill: #334155; " +
                "-fx-font-size: 13px; -fx-font-weight: 600; -fx-background-radius: 8px; " +
                "-fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-padding: 9px 18px; -fx-cursor: hand;");
        btnRetomar.setOnAction(e -> {
            datos.retomarMatricula(matricula);
            onBack.run();
        });

        Button btnCongelar = new Button("❄  Congelar");
        btnCongelar.setStyle("-fx-background-color: #2563eb; -fx-text-fill: white; " +
                "-fx-font-size: 13px; -fx-font-weight: 700; -fx-background-radius: 8px; " +
                "-fx-padding: 9px 22px; -fx-cursor: hand;");
        btnCongelar.setOnAction(e -> {
            String motivo = txtMotivo.getText() != null ? txtMotivo.getText().trim() : "";
            if (motivo.isEmpty()) {
                Alert a = new Alert(Alert.AlertType.WARNING, "Debe ingresar el motivo de la congelación.");
                a.showAndWait();
                txtMotivo.requestFocus();
                return;
            }
            int cant = spCantidad.getValue() != null ? spCantidad.getValue() : 1;
            String unidad = cbUnidad.getValue() != null ? cbUnidad.getValue() : "meses";
            try {
                datos.congelarMatricula(matricula, calcularDias(cant, unidad), motivo);
            } catch (RuntimeException error) {
                new Alert(Alert.AlertType.ERROR,
                        "No se pudo congelar la matricula. " + error.getMessage()).showAndWait();
                return;
            }
            onBack.run();
        });

        if ("Congelada".equalsIgnoreCase(matricula.estado())) {
            btnBox.getChildren().add(btnRetomar);
            // Deshabilitar campos si ya está congelada
            dpFecha.setDisable(true);
            spCantidad.setDisable(true);
            cbUnidad.setDisable(true);
            txtMotivo.setDisable(true);
        } else {
            btnBox.getChildren().addAll(btnRetomar, btnCongelar);
        }

        rightBody.getChildren().addAll(fFecha, fTiempo, fMotivo, cardFin, btnBox);
        cardRight.getChildren().addAll(rightHeader, rightBody);

        // ── Ensamble ───────────────────────────────────────────────────────
        contentRow.getChildren().addAll(cardLeft, cardRight);
        getChildren().addAll(header, contentRow);
    }

    /** Recalcula la nueva fecha de fin según la cantidad y unidad elegidas. */
    private void recalcularFin() {
        LocalDate base = matricula.fechaFin();
        int cant = spCantidad.getValue() != null ? spCantidad.getValue() : 1;
        String unidad = cbUnidad.getValue() != null ? cbUnidad.getValue() : "meses";
        LocalDate nuevaFecha = switch (unidad) {
            case "días"    -> base.plusDays(cant);
            case "semanas" -> base.plusWeeks(cant);
            default        -> base.plusMonths(cant); // meses
        };
        if (lblNuevoFin != null) {
            lblNuevoFin.setText(UIComponents.formatDate(nuevaFecha));
        }
        if (lblDiferido != null) {
            lblDiferido.setText("+" + cant + " " + unidad + " diferido" + (cant > 1 ? "s" : ""));
        }
    }

    /** Convierte cantidad+unidad a días exactos.
     *  Antes se redondeaba a meses enteros: pedir 10 días alargaba la membresía
     *  30, y la pantalla enseñaba una fecha distinta de la que se guardaba. */
    private int calcularDias(int cant, String unidad) {
        return switch (unidad) {
            case "días"    -> cant;
            case "semanas" -> cant * 7;
            default        -> (int) java.time.temporal.ChronoUnit.DAYS.between(
                    java.time.LocalDate.now(), java.time.LocalDate.now().plusMonths(cant));
        };
    }

    private Label campoLabel(String texto) {
        Label l = new Label(texto);
        l.setStyle("-fx-font-size: 10px; -fx-font-weight: 700; -fx-text-fill: #94a3b8; -fx-padding: 8px 0 0 0;");
        return l;
    }

    private Label campoValor(String texto) {
        Label l = new Label(texto);
        l.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #334155; -fx-padding: 8px 0 0 0;");
        return l;
    }
}

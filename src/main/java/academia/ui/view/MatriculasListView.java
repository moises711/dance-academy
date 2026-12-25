package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Instructor;
import academia.ui.model.Models.Matricula;
import academia.ui.service.DatosDemo;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;

public final class MatriculasListView extends VBox {

    private static final String FINALIZADA = "Finalizada";

    private final ObjectProperty<LocalDate> fechaConsulta = new SimpleObjectProperty<>();
    private final FilteredList<Matricula> filtered;
    private final TableView<Matricula> table = new TableView<>();
    private final Consumer<Matricula> onCongelar;
    private final Consumer<Matricula> onVerFicha;
    private final Runnable onNuevoInstructor;

    public MatriculasListView(Stage stage, Consumer<Matricula> onCongelar, Consumer<Matricula> onVerFicha) {
        this(stage, onCongelar, onVerFicha, null);
    }

    public MatriculasListView(Stage stage, Consumer<Matricula> onCongelar, Consumer<Matricula> onVerFicha, Runnable onNuevoInstructor) {
        this(stage, onCongelar, onVerFicha, onNuevoInstructor, DatosDemo.getInstance().getMatriculas(),
                DatosDemo.getInstance().getInstructores(), Clock.system(ZoneId.of("America/Lima")));
    }

    MatriculasListView(Stage stage, Consumer<Matricula> onCongelar, Consumer<Matricula> onVerFicha,
                       Runnable onNuevoInstructor, ObservableList<Matricula> matriculas,
                       List<Instructor> instructores, Clock reloj) {
        this.onCongelar = onCongelar;
        this.onVerFicha = onVerFicha;
        this.onNuevoInstructor = onNuevoInstructor;
        this.filtered = new FilteredList<>(matriculas, p -> true);
        fechaConsulta.set(LocalDate.now(reloj));
        sceneProperty().addListener((o, anterior, actual) -> {
            if (actual != null) fechaConsulta.set(LocalDate.now(reloj));
        });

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
                setPadding(new Insets(28, 32, 28, 32));
                setSpacing(24);
            }
        });

        // --- 1. CABECERA CON TÍTULO, BÚSQUEDA, FILTROS Y BOTONES ---
        academia.ui.ResponsiveToolbar topBar = new academia.ui.ResponsiveToolbar(12);
        topBar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("Matrículas");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");

        // Buscador estilo píldora
        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-background-radius: 9999px; " +
                "-fx-border-radius: 9999px; " +
                "-fx-padding: 0 14px; " +
                "-fx-pref-height: 38px;"
        );

        TextField txtBuscar = new TextField();
        txtBuscar.setPromptText("Buscar matrícula...");
        txtBuscar.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-font-size: 12px; -fx-padding: 0;");
        txtBuscar.setPrefWidth(160);
        searchBox.getChildren().addAll(Iconos.of("search", 15, "#94a3b8"), txtBuscar);

        // Filtro 1: Todos los estados (estilo píldora blanca)
        ComboBox<String> cbEstado = new ComboBox<>();
        cbEstado.getItems().addAll("Todos los estados", "Activa", "Pendiente", "Congelada",
                FINALIZADA, "Vencida", "Cancelada");
        cbEstado.setValue("Todos los estados");
        cbEstado.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-background-radius: 9999px; " +
                "-fx-border-radius: 9999px; " +
                "-fx-padding: 2px 10px; " +
                "-fx-font-size: 12px; " +
                "-fx-font-weight: 600; " +
                "-fx-pref-height: 38px;"
        );

        // Filtro 2: Todos los instructores (estilo píldora blanca, dinámico desde DatosDemo)
        ComboBox<String> cbInstructor = new ComboBox<>();
        cbInstructor.getItems().add("Todos los instructores");
        instructores.forEach(ins -> cbInstructor.getItems().add(ins.nombre()));
        // Añadir instructores de matrículas que no estén en la lista de instructores
        matriculas.stream()
                .map(m -> m.instructor())
                .filter(n -> n != null && !n.isBlank())
                .distinct()
                .filter(n -> !cbInstructor.getItems().contains(n))
                .forEach(n -> cbInstructor.getItems().add(n));
        cbInstructor.setValue("Todos los instructores");
        cbInstructor.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-background-radius: 9999px; " +
                "-fx-border-radius: 9999px; " +
                "-fx-padding: 2px 10px; " +
                "-fx-font-size: 12px; " +
                "-fx-font-weight: 600; " +
                "-fx-pref-height: 38px;"
        );

        Region spacerTop = new Region();
        HBox.setHgrow(spacerTop, Priority.ALWAYS);

        // Botón 1: "Nuevo instructor" (Outline azul con icono de persona)
        Button btnNuevoInstructor = new Button("Nuevo instructor", Iconos.of("person", 16, "#2563eb"));
        btnNuevoInstructor.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #2563eb; " +
                "-fx-border-width: 1.5px; " +
                "-fx-text-fill: #2563eb; " +
                "-fx-background-radius: 12px; " +
                "-fx-border-radius: 12px; " +
                "-fx-font-weight: 700; " +
                "-fx-font-size: 12px; " +
                "-fx-padding: 8px 18px; " +
                "-fx-cursor: hand;"
        );
        btnNuevoInstructor.setOnAction(e -> {
            if (this.onNuevoInstructor != null) {
                this.onNuevoInstructor.run();
            }
        });

        // Registro de un nuevo alumno desde Matrículas.
        Button btnNuevaMatricula = new Button("Nuevo alumno", Iconos.of("plus", 16, "white"));
        btnNuevaMatricula.setStyle(
                "-fx-background-color: #2563eb; " +
                "-fx-text-fill: white; " +
                "-fx-background-radius: 12px; " +
                "-fx-border-radius: 12px; " +
                "-fx-font-weight: 700; " +
                "-fx-font-size: 12px; " +
                "-fx-padding: 8px 20px; " +
                "-fx-cursor: hand; " +
                "-fx-effect: dropshadow(gaussian, rgba(37,99,235,0.25), 8, 0, 0, 2);"
        );
        btnNuevaMatricula.setOnAction(e -> {
            var modal = new NuevaMatriculaModal(stage, table::refresh);
            modal.showAndWait();
        });

        topBar.getChildren().addAll(title, searchBox, cbEstado, cbInstructor, spacerTop, btnNuevoInstructor, btnNuevaMatricula);

        // Filtros combinados
        Runnable aplicarFiltro = () -> {
            String q = txtBuscar.getText().trim().toLowerCase();
            String st = cbEstado.getValue();
            String ins = cbInstructor.getValue();
            filtered.setPredicate(m -> {
                boolean matchText = q.isEmpty() ||
                        m.alumnoNombre().toLowerCase().contains(q) ||
                        m.codigo().contains(q) ||
                        m.instructor().toLowerCase().contains(q);

                boolean matchEstado = "Todos los estados".equals(st) || st.equalsIgnoreCase(estadoVisible(m, fechaConsulta.get()));
                boolean matchInst = "Todos los instructores".equals(ins) || m.instructor().equalsIgnoreCase(ins);

                return matchText && matchEstado && matchInst;
            });
        };

        txtBuscar.textProperty().addListener((o, a, b) -> aplicarFiltro.run());
        cbEstado.valueProperty().addListener((o, a, b) -> aplicarFiltro.run());
        cbInstructor.valueProperty().addListener((o, a, b) -> aplicarFiltro.run());
        fechaConsulta.addListener((o, a, b) -> aplicarFiltro.run());

        // --- 2. TRES TARJETAS RESUMEN (ACTIVAS, CONGELADAS, PENDIENTES) ---
        academia.ui.ResponsiveRow cardsRow = new academia.ui.ResponsiveRow(20, 220);
        cardsRow.setAlignment(Pos.CENTER);

        VBox cardActivas = crearSummaryCardPill("check_circle", "#16a34a", "#dcfce7", "ACTIVAS", "Activa", matriculas);
        VBox cardCongeladas = crearSummaryCardPill("pause_circle", "#0284c7", "#e0f2fe", "CONGELADAS", "Congelada", matriculas);
        VBox cardPendientes = crearSummaryCardPill("schedule", "#d97706", "#fef3c7", "PENDIENTES", "Pendiente", matriculas);
        Tooltip.install(cardPendientes, new Tooltip("Matrículas que todavía tienen saldo pendiente"));

        HBox.setHgrow(cardActivas, Priority.ALWAYS);
        HBox.setHgrow(cardCongeladas, Priority.ALWAYS);
        HBox.setHgrow(cardPendientes, Priority.ALWAYS);
        cardsRow.getChildren().addAll(cardActivas, cardCongeladas, cardPendientes);

        // --- 3. TABLA Y FOOTER ---
        configureTable();

        var paginacion = new academia.ui.TablePagination<>(table, filtered);

        VBox tableContainer = new VBox(0, table, paginacion);
        tableContainer.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 16px; " +
                "-fx-background-radius: 16px; " +
                "-fx-overflow: hidden; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.03), 8, 0, 0, 2);"
        );
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(topBar, cardsRow, tableContainer);
    }

    private static String estadoVisible(Matricula matricula, LocalDate hoy) {
        String estado = matricula.estado();
        BigDecimal saldo = matricula.saldoPendiente();
        if ("Congelada".equalsIgnoreCase(estado) || "Cancelada".equalsIgnoreCase(estado)
                || "Sin plan".equalsIgnoreCase(matricula.tipoPlan()) || saldo == null) return estado;

        LocalDate fin = matricula.fechaFin();
        boolean pagada = saldo.signum() <= 0;
        if ("Vencida".equalsIgnoreCase(estado) || (fin != null && fin.isBefore(hoy))) {
            return pagada ? FINALIZADA : "Vencida";
        }
        if (pagada) return "Activa";

        return "Pendiente";
    }

    private VBox crearSummaryCardPill(String iconName, String iconColor, String iconBg, String labelText,
                                     String estado, ObservableList<Matricula> matriculas) {
        VBox card = new VBox(10);
        card.setStyle(
                "-fx-background-color: white; " +
                "-fx-border-color: #e2e8f0; " +
                "-fx-border-radius: 18px; " +
                "-fx-background-radius: 18px; " +
                "-fx-padding: 18px 24px; " +
                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.02), 8, 0, 0, 2);"
        );

        HBox row = new HBox(16);
        row.setAlignment(Pos.CENTER_LEFT);

        StackPane iconBox = new StackPane(Iconos.of(iconName, 20, iconColor));
        iconBox.setStyle(String.format(
                "-fx-background-color: %s; -fx-background-radius: 14px; -fx-pref-width: 46px; -fx-pref-height: 46px;",
                iconBg
        ));

        VBox textCol = new VBox(2);
        Label lbl = new Label(labelText);
        lbl.setStyle("-fx-font-size: 11px; -fx-font-weight: 700; -fx-text-fill: #64748b; -fx-letter-spacing: 0.5px;");
        Label val = new Label();
        val.textProperty().bind(Bindings.createStringBinding(() -> {
            LocalDate hoy = fechaConsulta.get();
            return Long.toString(matriculas.stream().filter(m -> estado.equalsIgnoreCase(estadoVisible(m, hoy))).count());
        }, matriculas, fechaConsulta));
        val.setStyle("-fx-font-size: 26px; -fx-font-weight: 800; -fx-text-fill: #0f172a;");
        textCol.getChildren().addAll(lbl, val);

        row.getChildren().addAll(iconBox, textCol);
        card.getChildren().add(row);
        return card;
    }

    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-background-color: transparent; -fx-border-color: transparent;");
        table.setMinHeight(380);

        // 1. CÓDIGO
        TableColumn<Matricula, String> colCod = new TableColumn<>("CÓDIGO");
        colCod.setMinWidth(60);
        colCod.setPrefWidth(75);
        colCod.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().codigo()));
        colCod.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-font-weight: 700; -fx-text-fill: #334155; -fx-alignment: center-left; -fx-padding: 0 0 0 16px;");
                }
            }
        });

        // 2. ALUMNO
        TableColumn<Matricula, String> colAlum = new TableColumn<>("ALUMNO");
        colAlum.setMinWidth(110);
        colAlum.setPrefWidth(150);
        colAlum.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().alumnoNombre()));
        colAlum.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-font-weight: 600; -fx-text-fill: #0f172a; -fx-alignment: center-left;");
                }
            }
        });

        // 3. INSTRUCTOR (Avatar circle + Name)
        TableColumn<Matricula, Void> colInst = new TableColumn<>("INSTRUCTOR");
        colInst.setMinWidth(110);
        colInst.setPrefWidth(140);
        colInst.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= table.getItems().size()) {
                    setGraphic(null);
                } else {
                    Matricula m = table.getItems().get(getIndex());
                    HBox box = new HBox(8);
                    box.setAlignment(Pos.CENTER_LEFT);

                    String nombre = m.instructor();
                    String iniciales = m.instructorIniciales();

                    String bg = switch (iniciales) {
                        case "DM" -> "#ffedd5";
                        case "SP" -> "#dcfce7";
                        case "CR" -> "#ccfbf1";
                        case "VS" -> "#fce7f3";
                        default -> "#e0f2fe";
                    };
                    String fg = switch (iniciales) {
                        case "DM" -> "#ea580c";
                        case "SP" -> "#15803d";
                        case "CR" -> "#0f766e";
                        case "VS" -> "#be185d";
                        default -> "#0284c7";
                    };

                    StackPane avatar = new StackPane(new Label(iniciales));
                    avatar.setStyle(String.format(
                            "-fx-background-color: %s; -fx-background-radius: 9999px; -fx-pref-width: 26px; -fx-pref-height: 26px;",
                            bg
                    ));
                    ((Label) avatar.getChildren().get(0)).setStyle(String.format(
                            "-fx-font-size: 10px; -fx-font-weight: 800; -fx-text-fill: %s;",
                            fg
                    ));

                    Label lblNom = new Label(nombre);
                    lblNom.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #334155;");

                    box.getChildren().addAll(avatar, lblNom);
                    setGraphic(box);
                }
            }
        });

        // 4. PLAN
        TableColumn<Matricula, String> colPlan = new TableColumn<>("PLAN");
        colPlan.setMinWidth(100);
        colPlan.setPrefWidth(130);
        colPlan.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().planDetalle()));
        colPlan.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-alignment: center-left;");
                }
            }
        });

        // 5. INICIO
        TableColumn<Matricula, String> colIni = new TableColumn<>("INICIO");
        colIni.setMinWidth(75);
        colIni.setPrefWidth(85);
        colIni.setCellValueFactory(c -> new ReadOnlyStringWrapper(UIComponents.formatDate(c.getValue().fechaInicio())));
        colIni.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-alignment: center-left;");
                }
            }
        });

        // 6. FIN
        TableColumn<Matricula, String> colFin = new TableColumn<>("FIN");
        colFin.setMinWidth(75);
        colFin.setPrefWidth(85);
        colFin.setCellValueFactory(c -> new ReadOnlyStringWrapper(UIComponents.formatDate(c.getValue().fechaFin())));
        colFin.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-text-fill: #475569; -fx-font-size: 12px; -fx-alignment: center-left;");
                }
            }
        });

        // 7. SALDO (S/)
        TableColumn<Matricula, BigDecimal> colSaldo = new TableColumn<>("SALDO\n(S/)");
        colSaldo.setMinWidth(70);
        colSaldo.setPrefWidth(80);
        colSaldo.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().saldoPendiente()));
        colSaldo.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(UIComponents.formatMoney(item));
                    if (item.compareTo(BigDecimal.ZERO) > 0) {
                        setStyle("-fx-font-weight: 700; -fx-text-fill: #d97706; -fx-alignment: center-left;");
                    } else {
                        setStyle("-fx-font-weight: 600; -fx-text-fill: #334155; -fx-alignment: center-left;");
                    }
                }
            }
        });

        // 8. ESTADO
        TableColumn<Matricula, String> colEstado = new TableColumn<>("ESTADO");
        colEstado.setMinWidth(88);
        colEstado.setPrefWidth(96);
        colEstado.setCellValueFactory(c -> Bindings.createStringBinding(
                () -> estadoVisible(c.getValue(), fechaConsulta.get()), fechaConsulta));
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                } else {
                    Label badge = new Label(item);
                    String colores = switch (item) {
                        case "Activa" -> "-fx-background-color: #dcfce7; -fx-text-fill: #16a34a;";
                        case "Pendiente" -> "-fx-background-color: #fef3c7; -fx-text-fill: #b45309;";
                        case "Congelada" -> "-fx-background-color: #e0f2fe; -fx-text-fill: #0284c7;";
                        case FINALIZADA -> "-fx-background-color: #f1f5f9; -fx-text-fill: #475569;";
                        default -> "-fx-background-color: #fee2e2; -fx-text-fill: #dc2626;";
                    };
                    badge.setStyle(colores + " -fx-background-radius: 9999px; -fx-padding: 3px 10px;"
                            + " -fx-font-weight: 700; -fx-font-size: 11px;");
                    setGraphic(badge);
                    setAlignment(Pos.CENTER_LEFT);
                }
            }
        });

        // 9. ACCIONES (Ver, Congelar/Retomar)
        TableColumn<Matricula, Matricula> colAcciones = new TableColumn<>("ACCIONES");
        colAcciones.setMinWidth(80);
        colAcciones.setPrefWidth(90);
        colAcciones.setSortable(false);
        colAcciones.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colAcciones.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Matricula item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }

                boolean congelada = "Congelada".equalsIgnoreCase(item.estado());

                // Botón Ver (ojo morado/azul)
                Button btnVer = iconActionBtn("eye", "#4f46e5");
                btnVer.setTooltip(new Tooltip("Ver ficha"));
                btnVer.setAccessibleText("Ver ficha");
                btnVer.setOnAction(e -> onVerFicha.accept(item));

                // Botón Congelar o Retomar (copo de nieve celeste / play)
                Button btnCongelar;
                if (congelada) {
                    btnCongelar = iconActionBtn("play", "#16a34a");
                    btnCongelar.setTooltip(new Tooltip("Retomar matrícula"));
                } else {
                    btnCongelar = iconActionBtn("snowflake", "#0284c7");
                    btnCongelar.setTooltip(new Tooltip("Congelar matrícula"));
                }
                btnCongelar.setAccessibleText(btnCongelar.getTooltip().getText());
                btnCongelar.setOnAction(e -> onCongelar.accept(item));

                if (!item.tipoPlan().contains("meses") && !congelada) {
                    btnCongelar.setDisable(true);
                    btnCongelar.setOpacity(0.35);
                }

                HBox box = new HBox(12, btnVer, btnCongelar);
                box.setAlignment(Pos.CENTER_LEFT);
                setGraphic(box);
            }

            private Button iconActionBtn(String icon, String iconColor) {
                Button btn = new Button("", Iconos.of(icon, 16, iconColor));
                btn.setStyle("-fx-background-color: transparent; -fx-padding: 3px 4px; -fx-cursor: hand;");
                btn.setOnMouseEntered(e -> btn.setStyle("-fx-background-color: #f1f5f9; -fx-background-radius: 4px; -fx-padding: 3px 4px; -fx-cursor: hand;"));
                btn.setOnMouseExited(e -> btn.setStyle("-fx-background-color: transparent; -fx-padding: 3px 4px; -fx-cursor: hand;"));
                return btn;
            }
        });

        table.getColumns().addAll(colCod, colAlum, colInst, colPlan, colIni, colFin, colSaldo, colEstado, colAcciones);
        table.setItems(filtered);
    }
}

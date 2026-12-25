package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Instructor;
import academia.ui.service.DatosDemo;
import academia.ui.service.InstructorService;
import academia.ui.view.FichaInstructorView.Contacto;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class InstructoresListView extends VBox {
    private final InstructorService instructorService;
    private final Runnable onNuevoInstructor;
    private final Consumer<Instructor> onVerFicha;
    private final Map<String, String> estadosDemo = new HashMap<>();
    private final Map<String, Contacto> contactosDemo = new HashMap<>();

    private TextField txtBuscar;
    private TableView<Instructor> table;
    private FilteredList<Instructor> filteredList;
    private Runnable aplicarFiltros;

    public InstructoresListView(Runnable onNuevoInstructor, Consumer<Instructor> onVerFicha) {
        this.instructorService = DatosDemo.getInstancia();
        this.onNuevoInstructor = onNuevoInstructor;
        this.onVerFicha = onVerFicha;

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
        // Cabecera superior
        academia.ui.ResponsiveToolbar cabecera = new academia.ui.ResponsiveToolbar(16);
        cabecera.setAlignment(Pos.CENTER_LEFT);

        Label lblTitulo = new Label("Instructores");
        lblTitulo.getStyleClass().add("page-title");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        // Buscador
        HBox searchBox = new HBox(8);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setStyle("-fx-background-color: white; -fx-border-color: #e2e8f0; -fx-border-radius: 8px; -fx-background-radius: 8px; -fx-padding: 0 10px;");
        searchBox.getChildren().addAll(
                Iconos.crear("search", 16, "-color-slate-400"),
                txtBuscar = new TextField()
        );
        txtBuscar.setPromptText("Buscar por nombre o disciplina...");
        txtBuscar.setPrefWidth(240);
        txtBuscar.setStyle("-fx-background-color: transparent; -fx-border-color: transparent; -fx-padding: 8px 0; -fx-font-size: 12px;");

        // Botón "+ Nuevo instructor"
        Button btnNuevo = new Button("Nuevo instructor", Iconos.crear("add", 16, "white"));
        btnNuevo.getStyleClass().addAll("button", "btn-primary");
        btnNuevo.setStyle("-fx-font-size: 12px; -fx-padding: 8px 16px;");
        btnNuevo.setOnAction(e -> {
            if (onNuevoInstructor != null) onNuevoInstructor.run();
        });

        var filtroEstado = new ComboBox<String>();
        filtroEstado.getItems().addAll("Todos los estados", "Activo", "Inactivo");
        filtroEstado.getSelectionModel().selectFirst();
        filtroEstado.setAccessibleText("Filtrar por estado");
        cabecera.getChildren().addAll(lblTitulo, spacer, searchBox, filtroEstado, btnNuevo);

        aplicarFiltros = () -> {
            String q = txtBuscar.getText().trim().toLowerCase();
            String estado = filtroEstado.getValue();
            filteredList.setPredicate(ins ->
                    (q.isEmpty() || ins.nombre().toLowerCase().contains(q)
                            || ins.disciplinas().stream().anyMatch(d -> d.toLowerCase().contains(q))
                            || contactoDe(ins).telefono().contains(q))
                    && (estado == null || "Todos los estados".equals(estado) || estado.equalsIgnoreCase(estadoVisible(ins))));
        };

        // Tarjeta con la tabla
        VBox cardTabla = new VBox(0);
        cardTabla.getStyleClass().add("card");
        VBox.setVgrow(cardTabla, Priority.ALWAYS);

        table = new TableView<>();
        table.getStyleClass().add("ritmo-table");
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        VBox.setVgrow(table, Priority.ALWAYS);

        // 1. Nombre con avatar
        TableColumn<Instructor, Void> colNombre = new TableColumn<>("NOMBRE");
        colNombre.setMinWidth(120);
        colNombre.setPrefWidth(160);
        colNombre.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= filteredList.size()) {
                    setGraphic(null);
                } else {
                    Instructor ins = filteredList.get(getIndex());
                    HBox box = new HBox(10);
                    box.setAlignment(Pos.CENTER_LEFT);

                    StackPane avatar = new StackPane(new Label(ins.iniciales()));
                    avatar.setStyle(String.format(
                            "-fx-background-color: %s; -fx-background-radius: 9999px; -fx-pref-width: 32px; -fx-pref-height: 32px;",
                            UIComponents.getBgColorDisciplina(!ins.disciplinas().isEmpty() ? ins.disciplinas().get(0) : "General")
                    ));
                    ((Label) avatar.getChildren().get(0)).setStyle(String.format(
                            "-fx-font-size: 11px; -fx-font-weight: 800; -fx-text-fill: %s;",
                            UIComponents.getColorDisciplina(!ins.disciplinas().isEmpty() ? ins.disciplinas().get(0) : "General")
                    ));

                    Label lblNom = new Label(ins.nombre());
                    lblNom.setStyle("-fx-font-weight: 700; -fx-font-size: 13px; -fx-text-fill: #0f172a;");

                    box.getChildren().addAll(avatar, lblNom);
                    setGraphic(box);
                }
            }
        });

        // 2. Disciplinas (chips)
        TableColumn<Instructor, Void> colDisc = new TableColumn<>("DISCIPLINAS");
        colDisc.setMinWidth(110);
        colDisc.setPrefWidth(160);
        colDisc.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= filteredList.size()) {
                    setGraphic(null);
                } else {
                    Instructor ins = filteredList.get(getIndex());
                    HBox chips = new HBox(4);
                    chips.setAlignment(Pos.CENTER_LEFT);
                    for (String d : ins.disciplinas()) {
                        chips.getChildren().add(UIComponents.crearChipDisciplina(d));
                    }
                    setGraphic(chips);
                }
            }
        });

        // 3. Teléfono
        TableColumn<Instructor, String> colTel = new TableColumn<>("TELÉFONO");
        colTel.setCellValueFactory(d -> new SimpleStringProperty(contactoDe(d.getValue()).telefono()));
        colTel.setMinWidth(85);
        colTel.setPrefWidth(100);

        // 4. Tarifa/Hora
        TableColumn<Instructor, String> colTarifa = new TableColumn<>("TARIFA/HORA");
        colTarifa.setCellValueFactory(d -> new SimpleStringProperty(UIComponents.formatMoney(d.getValue().tarifaHora())));
        colTarifa.setMinWidth(75);
        colTarifa.setPrefWidth(90);
        colTarifa.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item);
                    setStyle("-fx-font-weight: 700; -fx-text-fill: #0f172a;");
                }
            }
        });

        // 5. Estado
        TableColumn<Instructor, String> colEstado = new TableColumn<>("ESTADO");
        colEstado.setCellValueFactory(d -> new SimpleStringProperty(estadoVisible(d.getValue())));
        colEstado.setMinWidth(75);
        colEstado.setPrefWidth(85);
        colEstado.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setTooltip(null);
                } else {
                    var badge = UIComponents.crearBadgeEstado(item);
                    Instructor instructor = getTableView().getItems().get(getIndex());
                    boolean demo = estadosDemo.containsKey(instructor.nombre());
                    setGraphic(demo ? new VBox(2, badge, new Label("Demostración")) : badge);
                    setTooltip(demo ? new Tooltip("Estado temporal durante esta sesión") : null);
                }
            }
        });

        // 6. Acciones
        TableColumn<Instructor, Instructor> colAcc = new TableColumn<>("ACCIONES");
        colAcc.getStyleClass().add("table-actions");
        colAcc.setPrefWidth(120);
        colAcc.setMinWidth(110);
        colAcc.setSortable(false);
        colAcc.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue()));
        colAcc.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Instructor ins, boolean empty) {
                super.updateItem(ins, empty);
                if (empty || ins == null) {
                    setGraphic(null);
                    return;
                }

                Button btnPerfil = UIComponents.botonAccion("person", "#3465ff", "Ver perfil del instructor");
                btnPerfil.setDisable(onVerFicha == null);
                btnPerfil.setOnAction(e -> {
                    if (onVerFicha != null) onVerFicha.accept(ins);
                });

                boolean inactivo = "Inactivo".equalsIgnoreCase(estadoVisible(ins));
                String accionEstado = inactivo ? "Reactivar instructor" : "Dar de baja al instructor";
                Button btnBaja = UIComponents.botonAccion(inactivo ? "person_check" : "person_off",
                        "#e67700", accionEstado);
                btnBaja.setOnAction(e -> {
                    if (cambiarEstadoDemo(ins, accionEstado, inactivo)) {
                        aplicarFiltros.run();
                        table.refresh();
                    }
                });

                Button btnEliminar = UIComponents.botonAccion("delete", "#ff2424", "Eliminar registro");
                btnEliminar.setOnAction(e -> eliminarInstructor(ins));

                HBox acciones = new HBox(8, btnPerfil, btnBaja, btnEliminar);
                acciones.setAlignment(Pos.CENTER);
                setGraphic(acciones);
            }
        });

        table.getColumns().addAll(colNombre, colDisc, colTel, colTarifa, colEstado, colAcc);

        ObservableList<Instructor> master = instructorService.getInstructores();
        filteredList = new FilteredList<>(master, p -> true);
        table.setItems(filteredList);

        txtBuscar.textProperty().addListener((obs, ov, nv) -> aplicarFiltros.run());
        filtroEstado.valueProperty().addListener((obs, ov, nv) -> aplicarFiltros.run());

        cardTabla.getChildren().add(table);
        getChildren().addAll(cabecera, cardTabla);
    }

    public Contacto contactoDe(Instructor instructor) {
        return contactosDemo.getOrDefault(instructor.nombre(),
                new Contacto("", instructor.telefono() == null ? "" : instructor.telefono(), ""));
    }

    public void guardarContactoDemo(Instructor instructor, Contacto contacto) {
        contactosDemo.put(instructor.nombre(), contacto);
        aplicarFiltros.run();
        table.refresh();
    }

    public String estadoVisible(Instructor instructor) {
        return estadosDemo.getOrDefault(instructor.nombre(), instructor.estado());
    }

    private boolean cambiarEstadoDemo(Instructor instructor, String titulo, boolean reactivar) {
        String estado = reactivar ? "Activo" : "Inactivo";
        ButtonType aceptar = new ButtonType(titulo, ButtonBar.ButtonData.OK_DONE);
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "Demostración. El instructor figurará como " + estado + " en esta lista durante la sesión.",
                ButtonType.CANCEL, aceptar);
        confirmar.setTitle(titulo);
        confirmar.setHeaderText(instructor.nombre());
        confirmar.initOwner(getScene().getWindow());
        if (confirmar.showAndWait().filter(aceptar::equals).isEmpty()) return false;
        estadosDemo.put(instructor.nombre(), estado);
        return true;
    }

    private void eliminarInstructor(Instructor instructor) {
        ButtonType eliminar = new ButtonType("Eliminar instructor", ButtonBar.ButtonData.OK_DONE);
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "Se eliminará permanentemente este instructor. Los registros con clases, asistencias, liquidaciones o pagos vinculados deben conservarse.", ButtonType.CANCEL, eliminar);
        confirmar.setTitle("Eliminar instructor");
        confirmar.setHeaderText(instructor.nombre());
        confirmar.initOwner(getScene().getWindow());
        if (confirmar.showAndWait().filter(eliminar::equals).isEmpty()) return;
        try {
            DatosDemo.getInstance().eliminarInstructor(instructor.nombre());
            estadosDemo.remove(instructor.nombre());
            contactosDemo.remove(instructor.nombre());
        } catch (RuntimeException error) {
            Throwable causa = error.getCause() instanceof IllegalArgumentException ? error.getCause() : error;
            Alert aviso = new Alert(Alert.AlertType.WARNING, causa.getMessage(), ButtonType.OK);
            aviso.setHeaderText("No se pudo eliminar el instructor");
            aviso.initOwner(getScene().getWindow());
            aviso.showAndWait();
        }
    }
}

package academia.ui.view;

import academia.ui.Iconos;
import academia.ui.UIComponents;
import academia.ui.model.Models.Alumno;
import academia.ui.service.DatosDemo;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.transformation.FilteredList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;

import java.util.function.Consumer;
import java.util.LinkedHashMap;
import java.util.stream.Collectors;

public final class AlumnosListView extends VBox {
    private final DatosDemo datos = DatosDemo.getInstance();
    private final FilteredList<Alumno> filtered;
    private final TableView<Alumno> table = new TableView<>();
    private final Consumer<Alumno> onVerFicha;

    public AlumnosListView(Consumer<Alumno> onVerFicha) {
        this.onVerFicha = onVerFicha;
        this.filtered = new FilteredList<>(datos.getAlumnos(), p -> true);

        setSpacing(20);
        setPadding(new Insets(24));
        setMinWidth(0);

        widthProperty().addListener((obs, anterior, actual) -> {
            double w = actual.doubleValue();
            if (w < 700) {
                setPadding(new Insets(14));
                setSpacing(14);
            } else if (w < 950) {
                setPadding(new Insets(20));
                setSpacing(18);
            } else {
                setPadding(new Insets(28));
                setSpacing(24);
            }
        });

        // Encabezado
        var title = new Label("Alumnos");
        title.getStyleClass().add("page-title");

        var txtBuscar = new TextField();
        txtBuscar.setPromptText("Buscar por código, DNI o nombre...");
        txtBuscar.getStyleClass().add("text-input");
        txtBuscar.setPrefWidth(220);
        txtBuscar.setMinWidth(110);
        HBox.setHgrow(txtBuscar, Priority.ALWAYS);

        var cbEstado = new ComboBox<String>();
        cbEstado.getItems().addAll("Todos los estados", "Activo", "Por vencer", "Inactivo");
        cbEstado.setValue("Todos los estados");
        cbEstado.getStyleClass().add("combo-box");
        cbEstado.setMinWidth(120);

        Runnable aplicarFiltro = () -> {
            String q = txtBuscar.getText().trim().toLowerCase();
            String st = cbEstado.getValue();
            filtered.setPredicate(a -> {
                boolean matchText = q.isEmpty() || a.getNombreCompleto().toLowerCase().contains(q)
                    || a.codigo().contains(q) || a.dni().contains(q);
                boolean matchEstado = st.equals("Todos los estados") || a.estado().equalsIgnoreCase(st);
                return matchText && matchEstado;
            });
        };

        txtBuscar.textProperty().addListener((o, a, b) -> aplicarFiltro.run());
        cbEstado.valueProperty().addListener((o, a, b) -> aplicarFiltro.run());

        var searchBox = new HBox(8, Iconos.of("search", 18), txtBuscar);
        searchBox.setAlignment(Pos.CENTER_LEFT);
        searchBox.setMinWidth(130);

        academia.ui.ResponsiveToolbar topBar = new academia.ui.ResponsiveToolbar(14, title, UIComponents.spacer(), searchBox, cbEstado);
        topBar.setAlignment(Pos.CENTER_LEFT);

        // Tres tarjetas pequeñas arriba (datos en tiempo real)
        long totalAlumnos = datos.getAlumnos().size();
        long activos = datos.getAlumnos().stream().filter(a -> "Activo".equalsIgnoreCase(a.estado())).count();
        long porVencer = datos.getAlumnos().stream().filter(a -> "Por vencer".equalsIgnoreCase(a.estado())).count();

        var cardTotal = UIComponents.summaryCard("groups", "blue", "Total de alumnos", String.valueOf(totalAlumnos));
        var cardActivos = UIComponents.summaryCard("assignment", "green", "Activos", String.valueOf(activos));
        var cardPorVencer = UIComponents.summaryCard("bell", "red", "Por vencer", String.valueOf(porVencer));
        ((Label) cardTotal.lookup(".summary-value")).textProperty().bind(javafx.beans.binding.Bindings.size(datos.getAlumnos()).asString());
        ((Label) cardActivos.lookup(".summary-value")).textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                () -> Long.toString(datos.getAlumnos().stream().filter(a -> "Activo".equalsIgnoreCase(a.estado())).count()), datos.getAlumnos()));
        ((Label) cardPorVencer.lookup(".summary-value")).textProperty().bind(javafx.beans.binding.Bindings.createStringBinding(
                () -> Long.toString(datos.getAlumnos().stream().filter(a -> "Por vencer".equalsIgnoreCase(a.estado())).count()), datos.getAlumnos()));

        academia.ui.ResponsiveRow cardsRow = new academia.ui.ResponsiveRow(16, 180, cardTotal, cardActivos, cardPorVencer);

        // Tabla
        configureTable();

        var paginacion = new academia.ui.TablePagination<>(table, filtered);

        var tablePanel = new VBox(table, paginacion);
        tablePanel.getStyleClass().add("table-panel");
        VBox.setVgrow(table, Priority.ALWAYS);

        getChildren().addAll(topBar, cardsRow, tablePanel);
    }

    private void configureTable() {
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setMinHeight(380);

        var colCod = new TableColumn<Alumno, String>("CÓDIGO");
        colCod.setMinWidth(65);
        colCod.setPrefWidth(75);
        colCod.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().codigo()));

        var colDni = new TableColumn<Alumno, String>("DNI");
        colDni.setMinWidth(85);
        colDni.setPrefWidth(95);
        colDni.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().dni()));

        var colNom = new TableColumn<Alumno, String>("NOMBRE COMPLETO");
        colNom.setMinWidth(130);
        colNom.setPrefWidth(180);
        colNom.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().getNombreCompleto()));

        var colTel = new TableColumn<Alumno, String>("TELÉFONO");
        colTel.setMinWidth(85);
        colTel.setPrefWidth(100);
        colTel.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().telefono()));

        var colEst = new TableColumn<Alumno, String>("ESTADO");
        colEst.setMinWidth(75);
        colEst.setPrefWidth(85);
        colEst.setCellValueFactory(c -> new ReadOnlyStringWrapper(c.getValue().estado()));
        colEst.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(null);
                setGraphic(empty || item == null ? null : UIComponents.statusBadge(item));
            }
        });

        var colAcciones = new TableColumn<Alumno, Alumno>("ACCIONES");
        colAcciones.getStyleClass().add("table-actions");
        colAcciones.setPrefWidth(120);
        colAcciones.setMinWidth(110);
        colAcciones.setSortable(false);
        colAcciones.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue()));
        colAcciones.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Alumno item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }
                Button btnPerfil = UIComponents.botonAccion("person", "#3465ff", "Ver perfil del alumno");
                btnPerfil.setDisable(onVerFicha == null);
                btnPerfil.setOnAction(e -> {
                    if (onVerFicha != null) onVerFicha.accept(item);
                });

                boolean inactivo = "Inactivo".equalsIgnoreCase(item.estado());
                Button btnBaja = UIComponents.botonAccion(inactivo ? "person_check" : "person_off",
                        "#e67700", inactivo ? "Reactivar alumno" : "Dar de baja al alumno");
                btnBaja.setOnAction(e -> {
                    cambiarEstado(item, inactivo);
                    table.refresh();
                });

                Button btnEliminar = UIComponents.botonAccion("delete", "#ff2424", "Eliminar registro");
                btnEliminar.setOnAction(e -> eliminarRegistro(item));

                var box = new HBox(8, btnPerfil, btnBaja, btnEliminar);
                box.setAlignment(Pos.CENTER);
                setGraphic(box);
            }
        });

        table.getColumns().addAll(colCod, colDni, colNom, colTel, colEst, colAcciones);
        table.setItems(filtered);
    }

    private void cambiarEstado(Alumno alumno, boolean reactivar) {
        String titulo = reactivar ? "Reactivar alumno" : "Dar de baja al alumno";
        String detalle = reactivar ? "El alumno volverá a figurar como activo." : "El alumno quedará inactivo y conservará sus matrículas, pagos e historial.";
        if (!confirmar(titulo, alumno, detalle)) return;
        try {
            datos.cambiarEstadoAlumno(alumno.codigo(), reactivar);
        } catch (RuntimeException error) {
            mostrarError(error);
        }
    }

    private void eliminarRegistro(Alumno alumno) {
        try {
            var anulables = datos.pagosAnulables(alumno.codigo());
            var opciones = new LinkedHashMap<CheckBox, Long>();
            var detalle = new Label("El alumno y sus matrículas desaparecerán de las listas. Los pagos se conservarán en el historial y los cobros confirmados seguirán contando en los ingresos.");
            detalle.setWrapText(true);
            var contenido = new VBox(10, detalle);
            contenido.setPrefWidth(420);
            if (!anulables.isEmpty()) {
                var indicacion = new Label("Marca solo los pagos de prueba que quieras anular. Puedes elegir pagos de hoy o de los tres días calendario anteriores.");
                indicacion.setWrapText(true);
                var lista = new VBox(8);
                for (var pago : anulables) {
                    String referencia = pago.referencia().isBlank() ? "Pago #" + pago.id() : pago.referencia();
                    var opcion = new CheckBox("Anular " + referencia + " · "
                            + UIComponents.formatDate(pago.fecha()) + " · " + UIComponents.formatMoney(pago.monto()));
                    opcion.setWrapText(true);
                    opciones.put(opcion, pago.id());
                    lista.getChildren().add(opcion);
                }
                var scroll = new ScrollPane(lista);
                scroll.setFitToWidth(true);
                scroll.setMaxHeight(180);
                contenido.getChildren().addAll(indicacion, scroll);
            }
            var eliminar = new ButtonType("Eliminar alumno", ButtonBar.ButtonData.OK_DONE);
            var aviso = new Alert(Alert.AlertType.CONFIRMATION, "", ButtonType.CANCEL, eliminar);
            aviso.setTitle("Eliminar alumno");
            aviso.setHeaderText(alumno.nombreCompleto() + " · DNI " + alumno.dni() + " · Código " + alumno.codigo());
            aviso.getDialogPane().setContent(contenido);
            aviso.initOwner(getScene().getWindow());
            if (aviso.showAndWait().filter(eliminar::equals).isEmpty()) return;
            var pagosAAnular = opciones.entrySet().stream().filter(e -> e.getKey().isSelected())
                    .map(e -> e.getValue()).collect(Collectors.toSet());
            datos.eliminarAlumno(alumno.codigo(), pagosAAnular);
        } catch (RuntimeException error) {
            mostrarError(error);
        }
    }

    private boolean confirmar(String titulo, Alumno alumno, String detalle) {
        ButtonType aceptar = new ButtonType(titulo, ButtonBar.ButtonData.OK_DONE);
        Alert aviso = new Alert(Alert.AlertType.CONFIRMATION, detalle, ButtonType.CANCEL, aceptar);
        aviso.setTitle(titulo);
        aviso.setHeaderText(alumno.nombreCompleto() + " · DNI " + alumno.dni() + " · Código " + alumno.codigo());
        aviso.initOwner(getScene().getWindow());
        return aviso.showAndWait().filter(aceptar::equals).isPresent();
    }

    private void mostrarError(RuntimeException error) {
        Throwable causa = error.getCause() instanceof IllegalArgumentException ? error.getCause() : error;
        Alert aviso = new Alert(Alert.AlertType.WARNING, causa.getMessage(), ButtonType.OK);
        aviso.setHeaderText("No se pudo completar la operación");
        aviso.initOwner(getScene().getWindow());
        aviso.showAndWait();
    }
}

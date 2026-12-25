package academia.ui.view;

import academia.ui.ResponsiveRow;
import academia.ui.ResponsiveToolbar;
import academia.ui.UIComponents;
import academia.ui.model.Models.ClaseProgramada;
import academia.ui.model.Models.Instructor;
import academia.ui.service.DatosDemo;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.geometry.Pos;
import javafx.scene.control.TableCell;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

final class ActividadInstructorView {
    private record Asistencia(LocalDate fecha, String disciplina, String entrada, String salida, int retraso) {}

    private ActividadInstructorView() {}

    static VBox horarios(Instructor instructor, DatosDemo datos) {
        TableView<ClaseProgramada> tabla = tabla("Sin clases asignadas");
        tabla.getColumns().add(columna("Disciplina", ClaseProgramada::disciplina));
        tabla.getColumns().add(columna("Días", clase -> String.join(", ", clase.dias())));
        tabla.getColumns().add(columna("Horario", clase -> clase.horaInicio() + " – " + clase.horaFin()));
        tabla.getColumns().add(columna("Sala", ClaseProgramada::sala));
        tabla.setItems(datos.getClases().filtered(clase -> instructor.nombre().equals(clase.instructor())));
        return new VBox(tabla);
    }

    static VBox asistencias(Instructor instructor, DatosDemo datos) {
        ComboBox<String> mes = new ComboBox<>(FXCollections.observableArrayList(UIComponents.periodosMensuales()));
        mes.getSelectionModel().selectFirst();
        mes.setAccessibleText("Mes de asistencias");
        Label aTiempo = new Label();
        Label tardanzas = new Label();
        Label sesiones = new Label();
        ResponsiveRow resumen = new ResponsiveRow(12, 125,
                indicador("A TIEMPO", aTiempo, "punctual"),
                indicador("TARDANZAS", tardanzas, "late"),
                indicador("SESIONES DEL MES", sesiones, "sessions"));

        TableView<Asistencia> tabla = tabla("Sin asistencias registradas para este mes");
        tabla.getColumns().add(columna("Fecha", fila -> UIComponents.formatDate(fila.fecha())));
        TableColumn<Asistencia, String> colDisciplina = columna("Disciplina", Asistencia::disciplina);
        colDisciplina.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String valor, boolean vacio) {
                super.updateItem(valor, vacio);
                setGraphic(vacio || valor == null ? null : UIComponents.crearChipDisciplina(valor));
            }
        });
        tabla.getColumns().add(colDisciplina);
        tabla.getColumns().add(columna("Entrada", Asistencia::entrada));
        tabla.getColumns().add(columna("Salida", Asistencia::salida));
        tabla.getColumns().add(columna("Estado", fila ->
                fila.retraso() > 0 ? "Tardanza (" + fila.retraso() + " min)" : "A tiempo"));

        Runnable actualizar = () -> {
            var registros = datos.getLiquidacion(instructor.nombre(), mes.getValue());
            var filas = registros.stream().map(registro -> {
                var asistencia = datos.getAsistenciasInstructores(registro.fecha()).stream()
                        .filter(a -> instructor.nombre().equals(a.instructor())
                                && registro.horaProgramada().equals(a.horaProgramada())
                                && registro.horaEntrada().equals(a.horaEntradaReal()))
                        .findFirst();
                String disciplina = asistencia.map(a -> a.clase().split(" \\(", 2)[0]).orElse("—");
                String salida = asistencia.filter(a ->
                        datos.salidaInstructorMarcada(a.instructor(), a.clase(), registro.fecha()))
                        .map(a -> "Marcada").orElse("—");
                return new Asistencia(registro.fecha(), disciplina, registro.horaEntrada(), salida, registro.retrasoMinutos());
            }).filter(fila -> fila.entrada() != null && !fila.entrada().isBlank())
                    .sorted(Comparator.comparing(Asistencia::fecha).reversed().thenComparing(Asistencia::entrada))
                    .toList();
            tabla.getItems().setAll(filas);
            tabla.setPrefHeight(46 + 36 * Math.clamp(filas.size(), 2, 5));
            long retrasos = filas.stream().filter(fila -> fila.retraso() > 0).count();
            aTiempo.setText(Long.toString(filas.size() - retrasos));
            tardanzas.setText(Long.toString(retrasos));
            sesiones.setText(Integer.toString(filas.size()));
        };
        mes.valueProperty().addListener((obs, anterior, actual) -> actualizar.run());
        actualizar.run();
        var periodo = new ResponsiveToolbar(8, UIComponents.spacer(), mes);
        return new VBox(14, resumen, periodo, tabla);
    }

    private static HBox indicador(String titulo, Label valor, String estilo) {
        valor.getStyleClass().add("instructor-metric-value");
        Label etiqueta = new Label(titulo);
        etiqueta.setWrapText(true);
        HBox tarjeta = new HBox(6, etiqueta, UIComponents.spacer(), valor);
        tarjeta.setAlignment(Pos.CENTER_LEFT);
        tarjeta.getStyleClass().addAll("instructor-metric", estilo);
        return tarjeta;
    }

    private static <T> TableView<T> tabla(String vacio) {
        TableView<T> tabla = new TableView<>();
        tabla.getStyleClass().add("instructor-activity-table");
        tabla.setPlaceholder(new Label(vacio));
        tabla.setPrefHeight(220);
        return tabla;
    }

    private static <T> TableColumn<T, String> columna(String titulo, Function<T, String> valor) {
        TableColumn<T, String> columna = new TableColumn<>(titulo);
        columna.setPrefWidth(104);
        columna.setCellValueFactory(c -> new ReadOnlyStringWrapper(valor.apply(c.getValue())));
        return columna;
    }
}

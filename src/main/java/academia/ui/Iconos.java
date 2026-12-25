package academia.ui;

import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.materialdesign2.*;

public final class Iconos {
    private Iconos() {}

    public static FontIcon of(String name, int size) {
        FontIcon icon = switch (name.toLowerCase()) {
            case "dashboard" -> FontIcon.of(MaterialDesignV.VIEW_DASHBOARD_OUTLINE, size);
            case "matriculas", "matrículas", "assignment" -> FontIcon.of(MaterialDesignC.CLIPBOARD_TEXT_OUTLINE, size);
            case "alumnos", "group", "groups" -> FontIcon.of(MaterialDesignA.ACCOUNT_GROUP_OUTLINE, size);
            case "calendario", "calendario y horario", "calendario y horarios", "calendar", "calendar_today", "calendar_month" -> FontIcon.of(MaterialDesignC.CALENDAR_MONTH_OUTLINE, size);
            case "asistencias", "fact_check" -> FontIcon.of(MaterialDesignC.CHECKBOX_MARKED_CIRCLE_OUTLINE, size);
            case "pagos", "payments" -> FontIcon.of(MaterialDesignC.CASH_MULTIPLE, size);
            case "instructores", "sports" -> FontIcon.of(MaterialDesignA.ACCOUNT_TIE_OUTLINE, size);
            case "sorteos", "stars" -> FontIcon.of(MaterialDesignS.STAR_OUTLINE, size);
            case "finanzas", "monitoring" -> FontIcon.of(MaterialDesignC.CHART_LINE, size);
            case "reportes", "bar_chart" -> FontIcon.of(MaterialDesignF.FILE_CHART_OUTLINE, size);
            case "search" -> FontIcon.of(MaterialDesignM.MAGNIFY, size);
            case "bell", "notifications" -> FontIcon.of(MaterialDesignB.BELL_OUTLINE, size);
            case "plus", "add" -> FontIcon.of(MaterialDesignP.PLUS, size);
            case "arrow_back", "back" -> FontIcon.of(MaterialDesignA.ARROW_LEFT, size);
            case "chevron_left" -> FontIcon.of(MaterialDesignC.CHEVRON_LEFT, size);
            case "chevron_right" -> FontIcon.of(MaterialDesignC.CHEVRON_RIGHT, size);
            case "edit", "pencil" -> FontIcon.of(MaterialDesignP.PENCIL_OUTLINE, size);
            case "eye", "visibility" -> FontIcon.of(MaterialDesignE.EYE_OUTLINE, size);
            case "snowflake", "ac_unit" -> FontIcon.of(MaterialDesignS.SNOWFLAKE, size);
            case "play", "play_circle" -> FontIcon.of(MaterialDesignP.PLAY_CIRCLE_OUTLINE, size);
            case "print", "receipt" -> FontIcon.of(MaterialDesignP.PRINTER, size);
            case "dice", "casino" -> FontIcon.of(MaterialDesignD.DICE_5_OUTLINE, size);
            case "trophy", "emoji_events" -> FontIcon.of(MaterialDesignT.TROPHY_OUTLINE, size);
            case "date_range" -> FontIcon.of(MaterialDesignC.CALENDAR_RANGE_OUTLINE, size);
            case "gift", "card_giftcard" -> FontIcon.of(MaterialDesignG.GIFT_OUTLINE, size);
            case "sync", "refresh" -> FontIcon.of(MaterialDesignR.REFRESH, size);
            case "lock" -> FontIcon.of(MaterialDesignL.LOCK_OUTLINE, size);
            case "trash", "delete" -> FontIcon.of(MaterialDesignD.DELETE_OUTLINE, size);
            case "close" -> FontIcon.of(MaterialDesignC.CLOSE, size);
            case "check" -> FontIcon.of(MaterialDesignC.CHECK, size);
            case "check_circle", "check_circle_outline" -> FontIcon.of(MaterialDesignC.CHECK_CIRCLE_OUTLINE, size);
            case "pause", "pause_circle", "pause_circle_outline" -> FontIcon.of(MaterialDesignP.PAUSE_CIRCLE_OUTLINE, size);
            case "alert", "warning", "alert_outline", "alert_circle" -> FontIcon.of(MaterialDesignA.ALERT_OUTLINE, size);
            case "person" -> FontIcon.of(MaterialDesignA.ACCOUNT_OUTLINE, size);
            case "person_off" -> FontIcon.of(MaterialDesignA.ACCOUNT_OFF_OUTLINE, size);
            case "person_check" -> FontIcon.of(MaterialDesignA.ACCOUNT_CHECK_OUTLINE, size);
            case "weight", "monitor_weight" -> FontIcon.of(MaterialDesignS.SCALE_BATHROOM, size);
            case "graphic_eq" -> FontIcon.of(MaterialDesignE.EQUALIZER, size);
            case "sports_gymnastics", "gymnastics" -> FontIcon.of(MaterialDesignR.RUN_FAST, size);
            case "phone" -> FontIcon.of(MaterialDesignP.PHONE_OUTLINE, size);
            case "mail", "email" -> FontIcon.of(MaterialDesignE.EMAIL_OUTLINE, size);
            case "badge", "id_card" -> FontIcon.of(MaterialDesignC.CARD_ACCOUNT_DETAILS_OUTLINE, size);
            case "menu" -> FontIcon.of(MaterialDesignM.MENU, size);
            case "settings" -> FontIcon.of(MaterialDesignC.COG_OUTLINE, size);
            case "credit_card", "card" -> FontIcon.of(MaterialDesignC.CREDIT_CARD_OUTLINE, size);
            case "calendar_blank" -> FontIcon.of(MaterialDesignC.CALENDAR_BLANK_OUTLINE, size);
            case "clock", "time", "schedule" -> FontIcon.of(MaterialDesignC.CLOCK_OUTLINE, size);
            case "door", "room" -> FontIcon.of(MaterialDesignD.DOOR_OPEN, size);
            case "swap", "swap_horiz" -> FontIcon.of(MaterialDesignS.SWAP_HORIZONTAL, size);
            case "export", "download" -> FontIcon.of(MaterialDesignE.EXPORT_VARIANT, size);
            case "speedometer", "gauge" -> FontIcon.of(MaterialDesignS.SPEEDOMETER, size);
            case "whistle" -> FontIcon.of(MaterialDesignW.WHISTLE_OUTLINE, size);
            default -> FontIcon.of(MaterialDesignC.CIRCLE_SMALL, size);
        };
        icon.setStyle("-fx-font-family: 'Material Design Icons'; -fx-font-weight: normal;");
        return icon;
    }

    public static FontIcon of(String name, int size, String color) {
        FontIcon icon = of(name, size);
        if (color != null && !color.isEmpty()) {
            if (color.startsWith("-color-")) {
                icon.setStyle(icon.getStyle() + " -fx-icon-color: " + color + ";");
            } else {
                icon.setStyle(icon.getStyle() + " -fx-icon-color: " + color + ";");
            }
        }
        return icon;
    }

    public static FontIcon crear(String name, int size, String color) {
        return of(name, size, color);
    }

    public static FontIcon crear(String name, int size) {
        return of(name, size);
    }
}

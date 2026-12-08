package mx.uv.sgps.controller;

import java.util.function.Function;

import javafx.util.StringConverter;

import mx.uv.sgps.model.pojo.Area;
import mx.uv.sgps.model.pojo.CourseDetails;
import mx.uv.sgps.model.pojo.Tutor;
import mx.uv.sgps.model.pojo.WeekDay;
import mx.uv.sgps.service.manager.OperationContextManager;

/**
 *
 * @author brian
 */
final class AcademicConverters {

    private AcademicConverters() {
    }

    static <T> StringConverter<T> of(Function<T, String> text) {
        return new StringConverter<T>() {
            @Override
            public String toString(T item) {
                if (item == null) {
                    return "";
                }

                return text.apply(item);
            }

            @Override
            public T fromString(String value) {
                // The combo boxes are not editable, so text is never converted back.
                return null;
            }
        };
    }

    static StringConverter<Area> area() {
        return of(Area::getName);
    }

    static StringConverter<WeekDay> day() {
        return of(AcademicDialogs::dayText);
    }

    static StringConverter<Tutor> tutor() {
        return of(tutor -> OperationContextManager.getFullName(tutor.getUser()));
    }

    static StringConverter<CourseDetails> course() {
        return of(details -> details.getCourse().getNrc() + " - " + details.getSubjectName()
                + " (" + details.getAreaName() + ")");
    }
}

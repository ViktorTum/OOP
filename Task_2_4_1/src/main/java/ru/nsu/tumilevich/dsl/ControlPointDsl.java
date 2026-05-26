package ru.nsu.tumilevich.dsl;

import ru.nsu.tumilevich.model.ControlPoint;
/**
 * Groovy DSL object for a control point.
 */
public class ControlPointDsl {
    private final ControlPoint controlPoint;

    /**
     * Creates control point DSL object.
     *
     * @param controlPoint mutable control point model
     */
    public ControlPointDsl(ControlPoint controlPoint) {
        this.controlPoint = controlPoint;
    }

    public void tasks(Object... ids) {
        for (Object id : ids) {
            controlPoint.getTaskIds().add(id.toString());
        }
    }
}

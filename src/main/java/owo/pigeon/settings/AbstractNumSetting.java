package owo.pigeon.settings;

import java.util.function.Predicate;

public class AbstractNumSetting<N extends Number & Comparable<N>> extends AbstractSetting<N> {
    protected final N minValue;
    protected final N maxValue;
    protected final String unit;
    private AbstractNumSetting<N> linkedMin;
    private AbstractNumSetting<N> linkedMax;

    protected AbstractNumSetting(String name, N defaultValue, N minValue, N maxValue, String unit, Predicate<Boolean> visible) {
        super(name, defaultValue, visible);
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.unit = unit;
    }

    @Override
    public void setValue(N value) {
        if (value.compareTo(minValue) < 0) {
            value = minValue;
        } else if (value.compareTo(maxValue) > 0) {
            value = maxValue;
        }
        if (linkedMin != null && value.compareTo(linkedMin.getValue()) < 0) {
            linkedMin.setValue(value);
        }
        if (linkedMax != null && value.compareTo(linkedMax.getValue()) > 0) {
            linkedMax.setValue(value);
        }
        super.setValue(value);
    }

    public void linkMax(AbstractNumSetting<N> maxSetting) {
        this.linkedMax = maxSetting;
        maxSetting.linkedMin = this;
    }

    public N getMinValue() {
        return minValue;
    }

    public N getMaxValue() {
        return maxValue;
    }

    public String getUnit() {
        return unit;
    }
}

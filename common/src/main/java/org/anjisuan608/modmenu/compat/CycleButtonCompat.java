package org.anjisuan608.modmenu.compat;

import java.lang.reflect.Method;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.anjisuan608.modmenu.MapleModMenu;
import org.jspecify.annotations.Nullable;

/**
 * Runtime compatibility bridge for {@link CycleButton.Builder} across Minecraft 26.1 ~ 26.4.1.
 *
 * <p>In MC 26.4+, {@code CycleButton.Builder} methods return {@code AbstractCycleButton.Builder},
 * which causes {@code NoSuchMethodError} when bytecode compiled against 26.4 runs on 26.1 ~ 26.3.
 * Invoking the builder methods reflectively avoids binding to the covariant return type.
 */
public final class CycleButtonCompat {
    private CycleButtonCompat() {}

    @SuppressWarnings("unchecked")
    public static <T> AbstractWidget createCycleButton(
            int x,
            int y,
            int width,
            int height,
            Component label,
            T initialValue,
            T[] values,
            Function<T, Component> valueStringifier,
            @Nullable Function<T, Tooltip> tooltipFactory,
            boolean displayOnlyValue,
            BiConsumer<Object, T> onValueChange
    ) {
        try {
            Object builder = invokeStatic(CycleButton.class, "builder",
                    new Class<?>[]{Function.class, Object.class},
                    valueStringifier, initialValue);
            if (displayOnlyValue) {
                builder = invokeNoArg(builder, "displayOnlyValue");
            }
            builder = invokeSingleArg(builder, "withValues", Object[].class, values);
            if (tooltipFactory != null) {
                builder = invokeSingleArg(builder, "withTooltip", Function.class, tooltipFactory);
            }
            CycleButton.OnValueChange<T> callback = (button, newValue) -> onValueChange.accept(button, newValue);
            Object widget = invokeCreate(builder, x, y, width, height, label, callback);
            if (widget instanceof AbstractWidget abstractWidget) {
                return abstractWidget;
            }
        } catch (Throwable t) {
            MapleModMenu.LOGGER.error("Failed to create CycleButton via compat bridge, falling back to plain Button", t);
        }

        // Safe fallback button that still cycles through all values
        return createFallbackButton(x, y, width, height, label, initialValue, values, valueStringifier, tooltipFactory, displayOnlyValue, onValueChange);
    }

    public static AbstractWidget createOnOffButton(
            int x,
            int y,
            int width,
            int height,
            Component label,
            boolean initialValue,
            @Nullable Tooltip tooltip,
            BiConsumer<Object, Boolean> onValueChange
    ) {
        Boolean[] values = new Boolean[]{Boolean.TRUE, Boolean.FALSE};
        Function<Boolean, Component> stringifier = v -> v ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        Function<Boolean, Tooltip> tooltipFactory = tooltip != null ? _ -> tooltip : null;
        return createCycleButton(
                x, y, width, height,
                label,
                initialValue,
                values,
                stringifier,
                tooltipFactory,
                true,
                onValueChange
        );
    }

    private static <T> AbstractWidget createFallbackButton(
            int x,
            int y,
            int width,
            int height,
            Component label,
            T initialValue,
            T[] values,
            Function<T, Component> valueStringifier,
            @Nullable Function<T, Tooltip> tooltipFactory,
            boolean displayOnlyValue,
            BiConsumer<Object, T> onValueChange
    ) {
        int[] index = new int[]{0};
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(initialValue)) {
                index[0] = i;
                break;
            }
        }
        Component initialMsg = displayOnlyValue
                ? valueStringifier.apply(values[index[0]])
                : label.copy().append(": ").append(valueStringifier.apply(values[index[0]]));
        Button button = Button.builder(initialMsg, btn -> {
            index[0] = (index[0] + 1) % values.length;
            T next = values[index[0]];
            btn.setMessage(displayOnlyValue
                    ? valueStringifier.apply(next)
                    : label.copy().append(": ").append(valueStringifier.apply(next)));
            if (tooltipFactory != null) {
                btn.setTooltip(tooltipFactory.apply(next));
            }
            onValueChange.accept(btn, next);
        }).bounds(x, y, width, height).build();
        if (tooltipFactory != null) {
            button.setTooltip(tooltipFactory.apply(values[index[0]]));
        }
        return button;
    }

    private static Object invokeStatic(Class<?> owner, String name, Class<?>[] paramTypes, Object... args) throws Exception {
        Method method = findMethod(owner, name, paramTypes.length, paramTypes);
        return method.invoke(null, args);
    }

    private static Object invokeNoArg(Object target, String name) throws Exception {
        Method method = findMethod(target.getClass(), name, 0, new Class<?>[0]);
        return method.invoke(target);
    }

    private static Object invokeSingleArg(Object target, String name, Class<?> expectedParam, Object arg) throws Exception {
        Method method = findMethod(target.getClass(), name, 1, new Class<?>[]{expectedParam});
        return method.invoke(target, new Object[]{arg});
    }

    private static Object invokeCreate(Object target, int x, int y, int width, int height, Component label, Object onValueChange) throws Exception {
        for (Method method : target.getClass().getMethods()) {
            if (!method.getName().equals("create") || method.getParameterCount() != 6) {
                continue;
            }
            Class<?>[] params = method.getParameterTypes();
            if (params[0] == int.class && params[1] == int.class && params[2] == int.class && params[3] == int.class
                    && params[4].isAssignableFrom(Component.class)) {
                return method.invoke(target, x, y, width, height, label, onValueChange);
            }
        }
        throw new NoSuchMethodException("No matching create(int,int,int,int,Component,OnValueChange) on " + target.getClass().getName());
    }

    private static Method findMethod(Class<?> owner, String name, int paramCount, Class<?>[] expectedTypes) throws NoSuchMethodException {
        Method fallback = null;
        for (Method method : owner.getMethods()) {
            if (!method.getName().equals(name) || method.getParameterCount() != paramCount) {
                continue;
            }
            Class<?>[] actual = method.getParameterTypes();
            boolean exact = true;
            boolean assignable = true;
            for (int i = 0; i < paramCount; i++) {
                if (actual[i] != expectedTypes[i]) {
                    exact = false;
                }
                if (!actual[i].isAssignableFrom(expectedTypes[i])) {
                    assignable = false;
                }
            }
            if (exact) {
                return method;
            }
            if (assignable && fallback == null) {
                fallback = method;
            }
        }
        if (fallback != null) {
            return fallback;
        }
        throw new NoSuchMethodException(owner.getName() + "#" + name + " with " + paramCount + " parameters");
    }
}

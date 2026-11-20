package io.pengudev.opencomputers.api.machine;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * This annotation can be used for methods in an {@link io.pengudev.opencomputers.api.network.Environment} to mark them
 * for exposure to computers. Any method exposed like this can be enumerated and called from a computer that can see the
 * node of the environment.
 * <br>
 * Note that methods annotated with this interface must have the following signature:
 * <pre>
 *     Object[] f(Context context, Arguments arguments) throws Exception;
 * </pre>
 * <br>
 * The method may return <tt>null</tt> if it doesn't wish to return anything.
 * <br>
 * To raise an error, simply throw an exception. Lua convention is to return (null, "reason") for errors that are no
 * fault of the caller. Example: passing invalid arguments should generate an exception, failing to lookup something
 * should not
 * @see Context
 * @see Arguments
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Callback {
    /**
     * The name under which to make the callback available. Defaults to name of method if left empty.
     */
    String value() default "";

    /**
     * Whether this function may be called directly from the computer's executor thread instead of from the server thread
     * <br>
     * If set to true, it must be ensured anything in the callback is thread safe. This is mainly intended to allow
     * functions to perform faster than when called 'synchronously' (where the call takes at least on server tick).
     * <br>
     * Keep in mind that the node {@link io.pengudev.opencomputers.api.network.Network} is not thread safe. An exception
     * to this is {@link io.pengudev.opencomputers.api.network.Connector#changeBuffer(long)} which is synchronized, so
     * consumption/production of power in direct calls can be done safely.
     */
    boolean direct() default false;

    /**
     * The maximum number of direct calls that may be performed on this component in a single <em>tick</em> on a tier
     * two computer. This can be used to throttle call speed.
     * <br>
     * General rule, is to apply a limit if the callback allocates persisting memory (eg. memory that isn't feed once
     * the call returns), sends network messages, or uses any other kind of resource for which it'd be bad if it were to
     * be used from user programs in an unchecked, unregulated manner.
     * <br>
     * The limit does not apply when the method is invoked via a direct call to {@link io.pengudev.opencomputers.api.network.Component#invoke(String, Context, Object...)}
     * from the host side. Also, limit is per-computer.
     */
    int limit() default Integer.MAX_VALUE;

    /**
     * A documentation string that is made available to the computers the component this callback belongs to is
     * connected to. This allows in-game documentation of callbacks. It is a good idea to give a short description of
     * what a method does here, especially the expected parameters and return type.
     * <br>
     * The recommended format is either:
     * <br>
     * <tt>function(arg:type[, optionArg:type]):resultType -- Description.</tt>
     * <br>
     * or
     * <br>
     * <tt>function(arg:type[, optionArg:type]):resultType; Description.</tt>
     */
    String doc() default "";

    /**
     * Whether this callback should work like a getter. Callbacks that are getters do not appear as methods on a
     * component's proxy, but are instead accessed as fields.
     * <br>
     * Note: if read and write is needed for a field, you have to implement them in the same method. To differentiate
     * between contexts, check the number of arguments.
     * <br>
     * <em>Important</em>: this only works in environments (for components), it does not work for <tt>Value</tt> objects.
     * For userdata, use the <tt>apply</tt> method instead.
     */
    boolean getter() default false;

    /**
     * Whether this callback should work like a setter. Callbacks that are setters do not appear as methods on a
     * component's proxy, but are instead accessed as fields.
     * <br>
     * Note: if read and write is needed for a field, you have to implement them in the same method. To differentiate
     * between contexts, check the number of arguments.
     * <br>
     * <em>Important</em>: this only works in environments (for components), it does not work for <tt>Value</tt> objects.
     * For userdata, use the <tt>unapply</tt> method instead.
     */
    boolean setter() default false;
}

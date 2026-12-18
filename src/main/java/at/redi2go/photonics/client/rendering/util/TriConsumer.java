package at.redi2go.photonics.client.rendering.util;

/** Local replacement: commons-lang3 in 1.20.1 does not ship TriConsumer. */
@FunctionalInterface
public interface TriConsumer<T, U, V> {
   void accept(T t, U u, V v);
}

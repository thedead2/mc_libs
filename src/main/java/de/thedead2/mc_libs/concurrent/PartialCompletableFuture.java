package de.thedead2.mc_libs.concurrent;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Adaptation of CompletableFuture with a partial result cache.
 */
public class PartialCompletableFuture<T> {

    private final Function<T, T> cloneStrategy;
    private final BiFunction<T, Throwable, T> errorStrategy;
    private final AtomicReference<T> liveSnapshot;
    private final CompletableFuture<T> internalFuture;

    private PartialCompletableFuture(T initialValue, Function<T, T> cloneStrategy,
                                     BiFunction<T, Throwable, T> errorStrategy, CompletableFuture<T> future) {
        this.cloneStrategy = cloneStrategy;
        this.errorStrategy = errorStrategy;
        this.liveSnapshot = new AtomicReference<>(cloneStrategy.apply(initialValue));
        this.internalFuture = future;
    }

    // ==========================================
    // Internal Helper Methods
    // ==========================================


    private static <U> PartialCompletableFuture<U> createLink(
            U initialValue, Function<U, U> clone, BiFunction<U, Throwable, U> error, CompletableFuture<U> coreFuture) {

        PartialCompletableFuture<U> nextLink = new PartialCompletableFuture<>(initialValue, clone, error, coreFuture);
        coreFuture.thenAccept(nextLink.liveSnapshot::set);
        return nextLink;
    }


    @SuppressWarnings("unchecked")
    private static <In, Out> Out executeSafely(
            In input, Function<In, In> inputClone, Function<In, Out> task,
            Out initialOutput, Function<Out, Out> outputClone, BiFunction<Out, Throwable, Out> errorStrategy) {

        In isolatedInput = inputClone.apply(input);

        try {
            return task.apply(isolatedInput);
        }
        catch (Throwable t) {
            if (input != null && initialOutput != null && input.getClass().isAssignableFrom(initialOutput.getClass())) {
                Out partialResult = (Out) isolatedInput;
                return errorStrategy.apply(outputClone.apply(partialResult), t);
            }

            Out progressCache = outputClone.apply(initialOutput);
            return errorStrategy.apply(progressCache, t);
        }
    }


    // ==========================================
    // Static Initializer Methods
    // ==========================================

    public static <T> PartialCompletableFuture<T> supplyAsync(
            T initialValue, Function<T, T> clone, BiFunction<T, Throwable, T> error, Function<T, T> firstTask) {
        return supplyAsync(initialValue, clone, error, firstTask, ForkJoinPool.commonPool());
    }

    public static <T> PartialCompletableFuture<T> supplyAsync(
            T initialValue, Function<T, T> clone, BiFunction<T, Throwable, T> error, Function<T, T> firstTask, Executor executor) {

        CompletableFuture<T> coreFuture = CompletableFuture.supplyAsync(() ->
                        executeSafely(initialValue, clone, firstTask, initialValue, clone, error),
                executor
        );

        return createLink(initialValue, clone, error, coreFuture);
    }

    @SafeVarargs
    @SuppressWarnings("unchecked")
    public static <T> PartialCompletableFuture<List<T>> allOf(PartialCompletableFuture<T>... futures) {
        CompletableFuture<T>[] internalFutures = Arrays.stream(futures).map(f -> f.internalFuture).toArray(CompletableFuture[]::new);
        CompletableFuture<Void> allOfSignal = CompletableFuture.allOf(internalFutures);

        CompletableFuture<List<T>> combinedListFuture = allOfSignal.thenApply(v ->
                Arrays.stream(futures).map(f -> f.cloneStrategy.apply(f.internalFuture.join())).collect(Collectors.toList())
        );

        return createLink(List.of(), ArrayList::new, (list, t) -> list, combinedListFuture);
    }

    // ==========================================
    // Chaining Methods
    // ==========================================

    public <U> PartialCompletableFuture<U> thenApply(
            Function<T, U> nextTask, U nextInitialValue, Function<U, U> nextClone, BiFunction<U, Throwable, U> nextError) {

        CompletableFuture<U> chainedFuture = this.internalFuture.thenApply(previousResult ->
                executeSafely(previousResult, this.cloneStrategy, nextTask, nextInitialValue, nextClone, nextError)
        );

        return createLink(nextInitialValue, nextClone, nextError, chainedFuture);
    }

    public <U> PartialCompletableFuture<U> thenApplyAsync(
            Function<T, U> nextTask, U nextInitialValue, Function<U, U> nextClone, BiFunction<U, Throwable, U> nextError, Executor executor) {

        CompletableFuture<U> chainedFuture = this.internalFuture.thenApplyAsync(previousResult ->
                        executeSafely(previousResult, this.cloneStrategy, nextTask, nextInitialValue, nextClone, nextError),
                executor
        );

        return createLink(nextInitialValue, nextClone, nextError, chainedFuture);
    }

    public <U, V> PartialCompletableFuture<V> thenCombine(
            PartialCompletableFuture<U> other, BiFunction<T, U, V> combinator,
            V nextInitialValue, Function<V, V> nextClone, BiFunction<V, Throwable, V> nextError) {

        CompletableFuture<V> combinedFuture = this.internalFuture.thenCombine(other.internalFuture, (res1, res2) ->
                // Nutzt den sicheren Wrapper für die Kombination der beiden Teilergebnisse
                executeSafely(res1, this.cloneStrategy, (iso1) -> combinator.apply(iso1, other.cloneStrategy.apply(res2)), nextInitialValue, nextClone, nextError)
        );

        return createLink(nextInitialValue, nextClone, nextError, combinedFuture);
    }

    public <U, V> PartialCompletableFuture<V> thenCombineAsync(
            PartialCompletableFuture<U> other, BiFunction<T, U, V> combinator,
            V nextInitialValue, Function<V, V> nextClone, BiFunction<V, Throwable, V> nextError, Executor executor) {

        CompletableFuture<V> combinedFuture = this.internalFuture.thenCombineAsync(other.internalFuture, (res1, res2) ->
                        executeSafely(res1, this.cloneStrategy, (iso1) -> combinator.apply(iso1, other.cloneStrategy.apply(res2)), nextInitialValue, nextClone, nextError),
                executor
        );

        return createLink(nextInitialValue, nextClone, nextError, combinedFuture);
    }


    public <U> PartialCompletableFuture<U> applyToEither(
            PartialCompletableFuture<T> other, Function<T, U> action,
            U nextInitialValue, Function<U, U> nextClone, BiFunction<U, Throwable, U> nextError) {

        CompletableFuture<U> eitherFuture = this.internalFuture.applyToEither(other.internalFuture, fastResult ->
                executeSafely(fastResult, this.cloneStrategy, action, nextInitialValue, nextClone, nextError)
        );

        return createLink(nextInitialValue, nextClone, nextError, eitherFuture);
    }

    public PartialCompletableFuture<T> exceptionally(Function<Throwable, T> fallbackAction) {
        CompletableFuture<T> exceptionallyFuture = this.internalFuture.exceptionally(fallbackAction::apply);
        return createLink(this.liveSnapshot.get(), this.cloneStrategy, this.errorStrategy, exceptionallyFuture);
    }

    // ==========================================
    // Lifecycle Methods
    // ==========================================

    public T getOrPartial(boolean cancelIfRunning, Consumer<String> statusLogger) {
        if (this.internalFuture.isDone()) {
            statusLogger.accept("Kette ist bereits vollständig abgeschlossen.");
            return this.internalFuture.join();
        }
        if (cancelIfRunning) {
            this.internalFuture.cancel(true);
            statusLogger.accept("Kette wurde im Hintergrund abgebrochen! Gebe unvollständiges Teilergebnis aus.");
        } else {
            statusLogger.accept("Kette läuft noch im Hintergrund. Gebe aktuellen Schnappschuss aus.");
        }
        return this.cloneStrategy.apply(this.liveSnapshot.get());
    }

    public T join() { return this.internalFuture.join(); }
    public boolean isDone() { return this.internalFuture.isDone(); }

    public void thenAccept(Consumer<T> action) { this.internalFuture.thenAccept(action); }
    public void thenAcceptAsync(Consumer<T> action) { this.thenAcceptAsync(action, ForkJoinPool.commonPool()); }
    public void thenAcceptAsync(Consumer<T> action, Executor executor) { this.internalFuture.thenAcceptAsync(action, executor); }

    public boolean complete(T value) {
        this.liveSnapshot.set(value);
        return this.internalFuture.complete(value);
    }

    public boolean completeExceptionally(Throwable ex) {
        return this.internalFuture.completeExceptionally(ex);
    }

    public static <T> PartialCompletableFuture<T> completedFuture(T value) {
        return new PartialCompletableFuture<>(value, val -> val, (val, t) -> val, CompletableFuture.completedFuture(value));
    }

    public PartialCompletableFuture<T> completeOnTimeout(long timeout, TimeUnit unit) {
        String msg = "Timeout of " + timeout + " " + unit.name() + " reached.";

        CompletableFuture<T> timeoutTrigger = CompletableFuture.<T>failedFuture(new RuntimeException(msg))
                .completeOnTimeout(null, timeout, unit)
                .thenApply(v -> this.errorStrategy.apply(this.liveSnapshot.get(), new TimeoutException(msg)));

        this.internalFuture.acceptEither(timeoutTrigger, value -> {
            if (!this.internalFuture.isDone()) {
                this.internalFuture.complete(value);
            }
        });

        return this;
    }

    public static final class Utils {

        // Privater Konstruktor, da reine Utility-Klasse
        private Utils() {}

        // ==========================================
        // STRATEGIEN FÜR MAPS (Speziell ConcurrentHashMap)
        // ==========================================

        /**
         * Erstellt eine Klon-Strategie für Maps.
         */
        public static <K, V> Function<Map<K, V>, Map<K, V>> mapClone() {
            return ConcurrentHashMap::new;
        }

        /**
         * Erstellt eine Fehler-Strategie für Maps.
         * Fügt im Fehlerfall den Fehler als Eintrag mit einem speziellen Error-Key hinzu.
         *
         * @param errorKeyId Der Key (z.B. ein ResourceLocation oder String), unter dem der Fehler gespeichert wird.
         * @param errorValueMapper Wandelt die Exception-Meldung in den passenden Value-Typ der Map um.
         */
        public static <K, V> BiFunction<Map<K, V>, Throwable, Map<K, V>> mapError(K errorKeyId, Function<String, V> errorValueMapper) {
            return (map, throwable) -> {
                Map<K, V> errorMap = new ConcurrentHashMap<>(map);
                String msg = "[" + throwable.getClass().getSimpleName() + "] " + throwable.getMessage();
                errorMap.put(errorKeyId, errorValueMapper.apply(msg));
                return errorMap;
            };
        }

        // ==========================================
        // STRATEGIEN FÜR LISTEN
        // ==========================================

        /**
         * Erstellt eine Klon-Strategie für Listen (ArrayList).
         */
        public static <E> Function<List<E>, List<E>> listClone() {
            return ArrayList::new;
        }

        /**
         * Erstellt eine Fehler-Strategie für Listen, die den Fehler als Element an das Ende der Liste anhängt.
         *
         * @param errorElementMapper Wandelt die Exception in den passenden Element-Typ der Liste um.
         */
        public static <E> BiFunction<List<E>, Throwable, List<E>> listError(Function<String, E> errorElementMapper) {
            return (list, throwable) -> {
                List<E> errorList = new ArrayList<>(list);
                String msg = "Pipeline-Fehler: [" + throwable.getClass().getSimpleName() + "] " + throwable.getMessage();
                errorList.add(errorElementMapper.apply(msg));
                return errorList;
            };
        }

        // ==========================================
        // STRATEGIEN FÜR SETS (Thread-sichere Sets)
        // ==========================================

        /**
         * Erstellt eine Klon-Strategie für Sets. Nutzt ein ConcurrentHashMap-backed Set für Thread-Sicherheit.
         */
        public static <E> Function<Set<E>, Set<E>> setClone() {
            return (set) -> {
                Set<E> newSet = ConcurrentHashMap.newKeySet();
                newSet.addAll(set);
                return newSet;
            };
        }

        /**
         * Erstellt eine Fehler-Strategie für Sets. Fügt die Fehlermeldung als Element hinzu.
         */
        @SuppressWarnings("unchecked")
        public static <E> BiFunction<Set<E>, Throwable, Set<E>> setError(Function<String, E> errorElementMapper) {
            return (set, throwable) -> {
                Set<E> errorSet = (Set<E>) setClone().apply((Set<Object>) set);
                String msg = "Fehler: " + throwable.getMessage();
                errorSet.add(errorElementMapper.apply(msg));
                return errorSet;
            };
        }

        // ==========================================
        // STRATEGIEN FÜR STRINGS
        // ==========================================

        /**
         * Da Strings in Java unmodifizierbar (immutable) sind, reicht die Identitätsfunktion.
         */
        public static Function<String, String> stringClone() {
            return (s) -> s;
        }

        /**
         * Hängt die Fehlermeldung einfach als neue Zeile an den bestehenden String an.
         */
        public static BiFunction<String, Throwable, String> stringError() {
            return (str, throwable) -> str + "\n[FEHLER: " + throwable.getMessage() + "]";
        }
    }

}

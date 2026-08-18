package de.thedead2.mc_libs.collection;

import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.*;
import java.util.stream.Collectors;


public class CollectionHelper {


    public static <T, R, V> HashMap<R, V> convertMapKeys(Map<T, V> oldMap, Function<T, R> keyConverter) {
        return convertMapKeys(oldMap, Maps::newHashMapWithExpectedSize, keyConverter);
    }


    public static <T, R, V, U extends Map<R, V>> U convertMapKeys(Map<T, V> oldMap, @NotNull IntFunction<U> mapFactory, Function<T, R> keyConverter) {
        return convertMapKeys(oldMap, mapFactory, keyConverter, (v1, v2) -> v2);
    }

    public static <T, R, V, U extends Map<R, V>> U convertMapKeys(Map<T, V> oldMap, @NotNull IntFunction<U> mapFactory, Function<T, R> keyConverter, BiFunction<V, V, V> mergeFunction) {
        U newMap = mapFactory.apply(oldMap.size());
        oldMap.forEach((t, v) -> {
            R r = keyConverter.apply(t);
            newMap.merge(r, v, mergeFunction);
        });
        return newMap;
    }


    public static <T, R, V> HashMap<T, V> convertMapValues(Map<T, R> oldMap, Function<R, V> valueConverter) {
        return convertMapValues(oldMap, Maps::newHashMapWithExpectedSize, valueConverter);
    }


    public static <T, R, V, U extends Map<T, V>> U convertMapValues(Map<T, R> oldMap, @NotNull IntFunction<U> mapFactory, Function<R, V> valueConverter) {
        U newMap = mapFactory.apply(oldMap.size());
        oldMap.forEach((t, r) -> {
            V v = valueConverter.apply(r);
            newMap.put(t, v);
        });
        return newMap;
    }


    public static <T, R, V, W> HashMap<T, R> convertMap(Map<V, W> oldMap, Function<V, T> keyConverter, Function<W, R> valueConverter) {
        return convertMap(oldMap, Maps::newHashMapWithExpectedSize, keyConverter, valueConverter);
    }

    public static <T, R, V, W, X extends Map<T, R>> X convertMap(Map<V, W> oldMap, @NotNull IntFunction<X> mapFactory, Function<V, T> keyConverter, Function<W, R> valueConverter) {
        return convertMap(oldMap, mapFactory, keyConverter, valueConverter, (r1, r2) -> r2);
    }

    public static <T, R, V, W, X extends Map<T, R>> X convertMap(Map<V, W> oldMap, @NotNull IntFunction<X> mapFactory, Function<V, T> keyConverter, Function<W, R> valueConverter, BiFunction<R, R, R> mergeFunction) {
        X newMap = mapFactory.apply(oldMap.size());
        oldMap.forEach((v, w) -> {
            T t = keyConverter.apply(v);
            R r = valueConverter.apply(w);

            newMap.merge(t, r, mergeFunction);
        });
        return newMap;
    }


    public static <T, V> List<V> convertCollectionToList(Collection<T> oldCollection, Function<T, V> valueConverter) {
        return convertCollection(oldCollection, Lists::newArrayListWithExpectedSize, valueConverter);
    }


    public static <T, V, R extends Collection<V>> R convertCollection(Collection<T> oldCollection, @NotNull IntFunction<R> collectionFactory, Function<T, V> valueConverter) {
        R newCollection = collectionFactory.apply(oldCollection.size());
        oldCollection.forEach(t -> {
            V v = valueConverter.apply(t);
            newCollection.add(v);
        });
        return newCollection;
    }


    public static <T> Set<T> filterSet(Set<T> set, Predicate<T> filter) {
        return filterCollection(set, HashSet::new, filter);
    }

    public static <T> List<T> filterList(List<T> list, Predicate<T> filter) {
        return filterCollection(list, ArrayList::new, filter);
    }

    public static <T, V extends Collection<T>> V filterCollection(V collection, Function<V, V> copyAction, Predicate<T> filter) {
        V collectionCopy = copyAction.apply(collection);
        collectionCopy.removeIf(t -> !filter.test(t));
        return collectionCopy;
    }


    public static <T, V, R extends Map<T, V>> R filterMap(R map, Function<R, R> copyAction, BiPredicate<T, V> filter) {
        R mapCopy = copyAction.apply(map);
        mapCopy.entrySet().removeIf(entry -> !filter.test(entry.getKey(), entry.getValue()));
        return mapCopy;
    }


    public static <T> Optional<T> findObjectWithHighestCount(Collection<T> collection) {
        if (collection == null || collection.isEmpty()) return Optional.empty();

        Map<T, Long> objectGroups = collection.stream()
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));

        return objectGroups.entrySet().stream()
                .max(Map.Entry.comparingByValue()) // Linear O(n) search
                .map(Map.Entry::getKey);
    }


    @SafeVarargs
    public static <T> Collection<T> concatenate(Collection<T> targetCollection, Collection<T>... collections) {
        for(Collection<T> collection : collections) {
            targetCollection.addAll(collection);
        }

        return targetCollection;
    }


    @SafeVarargs
    public static <T, V> Map<T, V> concatenate(Map<T, V> targetMap, Map<T, V>... maps) {
        for(Map<T, V> map : maps) {
            targetMap.putAll(map);
        }

        return targetMap;
    }
}

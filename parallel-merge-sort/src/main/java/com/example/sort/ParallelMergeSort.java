package com.example.sort;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.logging.Logger;

public class ParallelMergeSort {

    private static final Logger log = Logger.getLogger(ParallelMergeSort.class.getName());

    public static <T> List<T> sort(List<T> data, Comparator<T> comparator, int threads) {

        if (threads < 1) {
            throw new IllegalArgumentException("Количество потоков должно быть больше нуля");
        }

        if (data.size() <= 1) {
            return new ArrayList<>(data);
        }

        int threadCount = Math.min(threads, data.size());

        try (ExecutorService executor = Executors.newFixedThreadPool(threadCount)) {

            List<List<T>> parts = split(data, threadCount);
            List<Callable<List<T>>> tasks = new ArrayList<>();

            log.info("Первоначальное количество потоков: " + threadCount);

            for (List<T> part : parts) {
                tasks.add(() -> {
                    log.info(Thread.currentThread().getName() + " сортирует элементов: " + part.size());
                    return mergeSort(part, comparator);
                });
            }

            parts = executeTasks(executor, tasks);

            int stage = 1;

            while (parts.size() > 1) {

                tasks = new ArrayList<>();

                for (int i = 0; i < parts.size(); i += 2) {

                    List<T> left = parts.get(i);

                    if (i + 1 < parts.size()) {

                        List<T> right = parts.get(i + 1);

                        tasks.add(() -> {
                            log.info(Thread.currentThread().getName() + " объединяет " + left.size() + " и " + right.size() + " элементов");
                            return merge(left, right, comparator);
                        });

                    } else {
                        tasks.add(() -> left);
                    }
                }

                log.info("Этап слияния: " + stage + ". Количество задач: " + tasks.size());

                parts = executeTasks(executor, tasks);

                stage++;
            }

            return parts.get(0);

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Сортировка прервана", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Ошибка выполнения сортировки", e.getCause());
        }
    }

    private static <T> List<List<T>> split(List<T> data, int threads) {

        List<List<T>> parts = new ArrayList<>();

        int size = data.size() / threads;
        int remainder = data.size() % threads;

        int start = 0;

        for (int i = 0; i < threads; i++) {

            int end = start + size;

            if (i >= threads - remainder) {
                end++;
            }

            parts.add(new ArrayList<>(data.subList(start, end)));

            start = end;
        }

        return parts;
    }

    private static <T> List<T> mergeSort(List<T> data, Comparator<T> comparator) {

        if (data.size() <= 1) {
            return data;
        }

        int middle = data.size() / 2;

        List<T> left = mergeSort(data.subList(0, middle), comparator);
        List<T> right = mergeSort(data.subList(middle, data.size()), comparator);

        return merge(left, right, comparator);
    }

    private static <T> List<T> merge(List<T> left, List<T> right, Comparator<T> comparator) {

        List<T> result = new ArrayList<>(left.size() + right.size());

        int i = 0;
        int j = 0;

        while (i < left.size() && j < right.size()) {

            if (comparator.compare(left.get(i), right.get(j)) <= 0) {
                result.add(left.get(i));
                i++;
            } else {
                result.add(right.get(j));
                j++;
            }
        }

        while (i < left.size()) {
            result.add(left.get(i));
            i++;
        }

        while (j < right.size()) {
            result.add(right.get(j));
            j++;
        }

        return result;
    }

    private static <T> List<List<T>> executeTasks(ExecutorService executor, List<Callable<List<T>>> tasks) throws InterruptedException, ExecutionException {

        List<Future<List<T>>> futures = executor.invokeAll(tasks);

        List<List<T>> results = new ArrayList<>();

        for (Future<List<T>> future : futures) {
            results.add(future.get());
        }

        return results;
    }
}
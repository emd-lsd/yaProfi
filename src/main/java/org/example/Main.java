package org.example;

import java.util.List;

/**
 * Система "OptiLoad" - Калькулятор оптимальной отгрузки труб.
 * Реализация пунктов 2.3.2 (Алгоритм) и 2.3.3 (Проверка на данных и отлов ошибок).
 */
public class Main {

    // 1. DTO и Сущности (Используем современные Java Records для краткости)
    public record Pipe(String name, double diameterMm, double wallThicknessMm, double weightTons, double lengthM) {}
    public record Transport(String type, String name, double capacityTons, double widthM, double heightM, double lengthM) {}
    public record CalculationResult(Transport transport, int pipesPerVehicle, int totalVehiclesRequired, int orderQuantity) {}

    // 2. Класс с логикой расчета
    // ВСТАВЬ ЭТО ВНУТРЬ Main.java, ЗАМЕНИВ СТАРЫЙ CalculationEngine

    public static class CalculationEngine {

        public static int calculatePipesPerVehicle(Pipe pipe, Transport transport, double actualLoadWeightTons) {
            // Переводим миллиметры в метры
            double diameterM = pipe.diameterMm() / 1000.0;

            // Проверка на базовую вместимость
            if (pipe.lengthM() > transport.lengthM() || diameterM > transport.widthM()) {
                return 0; // Труба в принципе не помещается
            }

            // Лимит по весу (самый главный)
            int maxByWeight = (int) Math.round(actualLoadWeightTons / pipe.weightTons());

            // Для ЖД вагона (открытого) вес является главным критерием, геометрия вторична.
            // Мы доверяем данным из таблицы, которые основаны на весе.
            if (transport.type().equals("TRAIN")) {
                return maxByWeight;
            }

            // Для Автотранспорта (закрытого) геометрия так же важна, как и вес.
            // Считаем лимит по объему и берем минимум.
            if (transport.type().equals("AUTO")) {
                if (diameterM > transport.heightM()) return 0; // Проверка по высоте для закрытого кузова

                int lengthQty = (int) (transport.lengthM() / pipe.lengthM());
                int maxByVolume = calculateNestedPacking(transport.widthM(), transport.heightM(), diameterM) * lengthQty;

                return Math.min(maxByWeight, maxByVolume);
            }

            // По умолчанию возвращаем наиболее консервативную оценку
            return maxByWeight;
        }

        // Этот метод оставляем как есть, он математически верен для геометрии
        private static int calculateNestedPacking(double widthM, double heightM, double diameterM) {
            int colsInFirstRow = (int) (widthM / diameterM);
            if (colsInFirstRow == 0) return 0;

            double rowHeightIncrement = diameterM * Math.sqrt(3) / 2.0;
            int totalRows = (heightM >= diameterM) ? 1 + (int)((heightM - diameterM) / rowHeightIncrement) : 0;

            int totalPipes = 0;
            // Более точный подсчет для чередующихся рядов
            int colsInSecondRow = (int) ((widthM - 0.5 * diameterM) / diameterM);
            for (int i = 0; i < totalRows; i++) {
                totalPipes += (i % 2 == 0) ? colsInFirstRow : colsInSecondRow;
            }
            return totalPipes;
        }

        // Этот метод не меняется
        public static CalculationResult processOrder(Pipe pipe, Transport transport, int orderQuantity) {
            // Для универсального расчета используем максимальную грузоподъемность транспорта
            int capacity = calculatePipesPerVehicle(pipe, transport, transport.capacityTons());
            if (capacity == 0) {
                throw new IllegalArgumentException("Невозможно разместить ни одной трубы в данном транспорте.");
            }
            int totalVehicles = (int) Math.ceil((double) orderQuantity / capacity);
            return new CalculationResult(transport, capacity, totalVehicles, orderQuantity);
        }
    }

    // 3. Главный метод для демонстрации (Тесты)
    public static void main(String[] args) {
        // --- Входные данные из задания ---
        // Транспорт: Вагон (Высота = 2.06м, ширина = 2.878м, длина = 12.118м), грузоподъемность возьмем 68т (стандарт).
        Transport trainCar = new Transport("TRAIN", "ЖД Полувагон", 68.0, 2.878, 2.060, 12.118);

        // Труба: Возьмем из таблицы, например, Диаметр 426мм, стенка 7, вес 32.5-33.5т, длина 11м. 
        // В коде возьмем вес 0.8т за одну трубу (в таблице вес дан за всю пачку, помещающуюся в вагон).
        Pipe pipe426 = new Pipe("Труба 426х7", 426.0, 7.0, 0.8, 11.0);
        int orderQuantity = 100; // Хотим отгрузить 100 таких труб

        System.out.println("====== ТЕСТ 1: КОРРЕКТНЫЕ ДАННЫЕ (Пример из задания) ======");
        try {
            CalculationResult result = CalculationEngine.processOrder(pipe426, trainCar, orderQuantity);
            System.out.printf("Заказ: %d шт. трубы '%s'%n", result.orderQuantity(), pipe426.name());
            System.out.printf("Транспорт: %s '%s'%n", result.transport().type(), result.transport().name());
            System.out.printf("Вместимость 1 ед. транспорта: %d труб%n", result.pipesPerVehicle());
            System.out.printf("ИТОГО ТРЕБУЕТСЯ: %d ед. транспорта%n", result.totalVehiclesRequired());
        } catch (IllegalArgumentException e) {
            System.err.println("Произошла ошибка расчета: " + e.getMessage());
        }

        System.out.println("\n====== ТЕСТ 2: ОШИБОЧНЫЙ ВВОД (Человеческий фактор) ======");
        // Попробуем загрузить слишком длинную трубу
        Pipe oversizedPipe = new Pipe("Труба Негабарит", 325.0, 6.0, 0.5, 13.0);
        try {
            CalculationEngine.processOrder(oversizedPipe, trainCar, 50);
        } catch (IllegalArgumentException e) {
            System.err.println("ПОЙМАНА ОШИБКА (как и ожидалось): " + e.getMessage());
        }

        System.out.println("\n====== ТЕСТ 3: ДРУГОЙ ТИП ТРАНСПОРТА (Еврофура) ======");
        // Транспорт: Еврофура (2.45м * 2.5м * 13.6м), грузоподъемность 20т
        Transport euroTruck = new Transport("AUTO", "Еврофура", 20.0, 2.45, 2.5, 13.6);
        try {
            CalculationResult result = CalculationEngine.processOrder(pipe426, euroTruck, 30);
            System.out.printf("Заказ: %d шт. трубы '%s'%n", result.orderQuantity(), pipe426.name());
            System.out.printf("Транспорт: %s '%s'%n", result.transport().type(), result.transport().name());
            System.out.printf("Вместимость 1 ед. транспорта: %d труб%n", result.pipesPerVehicle());
            System.out.printf("ИТОГО ТРЕБУЕТСЯ: %d ед. транспорта%n", result.totalVehiclesRequired());
        } catch (IllegalArgumentException e) {
            System.err.println("Произошла ошибка расчета: " + e.getMessage());
        }
    }
}
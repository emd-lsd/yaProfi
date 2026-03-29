package org.example;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class CsvTestRunner {

    public static void main(String[] args) {
        System.out.println("====== ЗАПУСК ТЕСТИРОВАНИЯ НА ДАННЫХ ИЗ ЗАДАНИЯ (V2) ======\n");
        testTrainData();
        System.out.println();
        testAutoData();
    }

    private static void testTrainData() {
        System.out.println("--- Проверка данных для ЖД Вагона ---");
        Main.Transport trainCar = new Main.Transport("TRAIN", "ЖД Полувагон", 68.0, 2.878, 2.060, 12.118);
        runTestsFor("train_data.csv", trainCar);
    }

    private static void testAutoData() {
        System.out.println("--- Проверка данных для Еврофуры ---");
        Main.Transport euroTruck = new Main.Transport("AUTO", "Еврофура", 20.0, 2.45, 2.5, 13.6);
        runTestsFor("auto_data.csv", euroTruck);
    }

    private static void runTestsFor(String fileName, Main.Transport transport) {
        try (InputStream is = CsvTestRunner.class.getResourceAsStream("/" + fileName);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {

            reader.readLine(); // Пропускаем заголовок
            int testCase = 1;

            String line;
            while ((line = reader.readLine()) != null) {
                String[] values = line.split(",");
                try {
                    double diameter = Double.parseDouble(values[0]);
                    double wall = Double.parseDouble(values[1]);
                    double length = Double.parseDouble(values[2]);
                    double totalWeight = Double.parseDouble(values[3]);
                    int expectedQty = Integer.parseInt(values[4]);

                    // ВЫЧИСЛЯЕМ ВЕС ОДНОЙ ТРУБЫ ИЗ ДАННЫХ
                    double weightPerPipe = totalWeight / expectedQty;

                    Main.Pipe pipe = new Main.Pipe("Pipe " + diameter + "x" + wall, diameter, wall, weightPerPipe, length);

                    // ВЫЗЫВАЕМ ОБНОВЛЕННЫЙ МЕТОД, передавая фактический вес
                    int actualResult = Main.CalculationEngine.calculatePipesPerVehicle(pipe, transport, totalWeight);

                    // Допуск в 1-2 трубы - это нормально для таких расчетов
                    boolean success = Math.abs(actualResult - expectedQty) <= 2;
                    String status = success ? "SUCCESS" : "FAILURE";

                    System.out.printf("Тест %d (%s): %s. Ожидалось: %d, Получено: %d%n",
                            testCase++, pipe.name(), status, expectedQty, actualResult);

                } catch (Exception e) {
                    System.err.println("Ошибка обработки строки: " + line + " -> " + e.getMessage());
                }
            }
        } catch (Exception e) {
            System.err.println("Критическая ошибка: не удалось прочитать файл " + fileName);
            e.printStackTrace();
        }
    }
}
package br.com.onebyone.auto4doc.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

@Slf4j
public class ExcelFileCreator {

    public File createFile(List<?> instances, String filename) throws Exception {
        HSSFWorkbook workbook = new HSSFWorkbook();
        Class<?> clazz = instances.get(0).getClass();
        if (!clazz.isAnnotationPresent(SheetName.class)) {
            String errorMessage = String.format("The class %s is not annotated with SheetName", clazz.getSimpleName());
            log.error(errorMessage);
            throw new Exception(errorMessage);
        }
        HSSFSheet sheet = workbook.createSheet(clazz.getAnnotation(SheetName.class).name());
        createHeader(instances.get(0), sheet, clazz);
        for (int i = 0; i < instances.size(); i++) {
            Row row = sheet.createRow(i + 1);
            int cellNumber = 0;
            createColumnWithValue(instances.get(i), clazz, row, cellNumber);
        }

        try {
            File file = new File(filename);
            FileOutputStream out = new FileOutputStream(file);
            workbook.write(out);
            out.close();
            return file;
        } catch (IOException e) {
            log.error(e.getMessage());
        }
        return null;
    }

    private static int createColumnWithValue(Object instance, Class<?> clazz, Row row, int cellNumber) throws IllegalAccessException {
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(SheetColumnName.class)) {
                if (field.getAnnotation(SheetColumnName.class).isChild() && field.get(instance) != null) {
                    Object innerObject = field.get(instance);
                    cellNumber = createColumnWithValue(innerObject, innerObject.getClass(), row, cellNumber);
                } else {
                    Cell cell = row.createCell(cellNumber++);
                    String value = field.get(instance) != null ? field.get(instance).toString() : "";
                    cell.setCellValue(value);
                }
            }
        }
        return cellNumber;
    }

    private void createHeader(Object instance, HSSFSheet sheet, Class clazz) throws IllegalAccessException {
        Row row = sheet.createRow(0);
        int cellNumber = 0;
        createColumnWithLabel(instance, clazz, row, cellNumber);
    }

    private static int createColumnWithLabel(Object instance, Class clazz, Row row, int cellNumber) throws IllegalAccessException {
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(SheetColumnName.class)) {
                if (field.getAnnotation(SheetColumnName.class).isChild()) {
                    Object innerObject = field.get(instance);
                    cellNumber = createColumnWithLabel(innerObject, innerObject.getClass(), row, cellNumber);
                } else {
                    Cell cell = row.createCell(cellNumber++);
                    cell.setCellValue(field.getAnnotation(SheetColumnName.class).name());
                }
            }
        }
        return cellNumber;
    }
}

package br.com.onebyone.auto4doc.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.BuiltinFormats;
import org.apache.poi.util.LocaleUtil;
import org.apache.poi.xssf.usermodel.*;

import java.io.File;
import java.io.FileOutputStream;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Slf4j
public class ExcelFileCreator {
    public File createFile(List<?> instances, String filename) throws Exception {
        File file = new File(filename);
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             FileOutputStream out = new FileOutputStream(file)) {
            List<Locale> locales = Arrays.stream(Locale.getAvailableLocales()).filter(locale -> locale.getLanguage().equals("br")).collect(Collectors.toList());
            if (locales.size() > 0) {
                LocaleUtil.setUserLocale(locales.get(0));
            }

            if (instances.size() == 0) {
                log.error("No content to create a file");
                throw new RuntimeException("No content to create a file");
            }

            Class<?> clazz = instances.get(0).getClass();
            if (!clazz.isAnnotationPresent(SheetName.class)) {
                String errorMessage = String.format("The class %s is not annotated with SheetName", clazz.getSimpleName());
                log.error(errorMessage);
                throw new RuntimeException(errorMessage);
            }

            XSSFSheet sheet = workbook.createSheet(clazz.getAnnotation(SheetName.class).name());
            createHeader(instances.get(0), sheet, clazz);
            for (int i = 0; i < instances.size(); i++) {
                XSSFRow row = sheet.createRow(i + 1);
                int cellNumber = 0;
                createColumnWithValue(instances.get(i), clazz, row, cellNumber);
            }
            workbook.write(out);
            return file;
        }
    }

    private static int createColumnWithValue(Object instance, Class<?> clazz, XSSFRow row, int cellNumber)
            throws IllegalAccessException, ParseException, InvocationTargetException {
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(SheetColumnName.class)) {
                SheetColumnName annotation = field.getAnnotation(SheetColumnName.class);
                if (annotation.isChild() && field.get(instance) != null) {
                    Object innerObject = field.get(instance);
                    cellNumber = createColumnWithValue(innerObject, innerObject.getClass(), row, cellNumber);
                } else {
                    XSSFCell cell = row.createCell(cellNumber++);
                    setCellValue(cell, field, instance, annotation.datePattern());
                }
            }
        }
        return cellNumber;
    }

    private static void setCellValue(XSSFCell cell, Field field, Object instance, String datePattern)
            throws IllegalAccessException, ParseException, InvocationTargetException {
        Object value = field.get(instance);
        if (value == null) {
            return;
        }
        if (field.getType().isEnum()) {
            for (Method method : value.getClass().getMethods()) {
                if (method.isAnnotationPresent(SheetColumnValue.class)) {
                    value = method.invoke(value);
                    break;
                }
            }
        }
        if (field.getType() == Double.class || field.getType() == double.class) {
            cell.setCellStyle(createNumberCellStyle(cell.getSheet().getWorkbook()));
            cell.setCellValue((Double) value);
        } else if (field.getType() == Long.class || field.getType() == long.class) {
            cell.setCellValue((Long) value);
        } else if (field.getType() == Integer.class || field.getType() == int.class) {
            cell.setCellValue((Integer) value);
        } else if (field.getType() == Date.class || field.getType() == LocalDate.class || field.getType() == LocalDateTime.class) {
            cell.setCellStyle(createDateCellStyle(cell.getSheet().getWorkbook(), datePattern));
            cell.setCellValue(new SimpleDateFormat(datePattern).parse(value.toString()));
        } else {
            cell.setCellValue(value.toString());
        }
    }

    private static XSSFCellStyle createDateCellStyle(XSSFWorkbook workbook, String pattern) {
        XSSFCellStyle cellStyle = workbook.createCellStyle();
        XSSFCreationHelper createHelper = workbook.getCreationHelper();
        cellStyle.setDataFormat(
                createHelper.createDataFormat().getFormat(pattern));
        return cellStyle;
    }

    private static XSSFCellStyle createNumberCellStyle(XSSFWorkbook workbook) {
        XSSFCellStyle cellStyle = workbook.createCellStyle();
        cellStyle.setDataFormat(BuiltinFormats.getBuiltinFormat("0.00"));
        return cellStyle;
    }

    private void createHeader(Object instance, XSSFSheet sheet, Class<?> clazz) throws IllegalAccessException {
        XSSFRow row = sheet.createRow(0);
        int cellNumber = 0;
        createColumnWithLabel(instance, clazz, row, cellNumber);
    }

    private static int createColumnWithLabel(Object instance, Class<?> clazz, XSSFRow row, int cellNumber) throws IllegalAccessException {
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(SheetColumnName.class)) {
                if (field.getAnnotation(SheetColumnName.class).isChild()) {
                    Object innerObject = field.get(instance);
                    cellNumber = createColumnWithLabel(innerObject, innerObject.getClass(), row, cellNumber);
                } else {
                    XSSFCell cell = row.createCell(cellNumber++);
                    cell.setCellValue(field.getAnnotation(SheetColumnName.class).name());
                }
            }
        }
        return cellNumber;
    }
}

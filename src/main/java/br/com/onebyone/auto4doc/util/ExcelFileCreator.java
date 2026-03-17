package br.com.onebyone.auto4doc.util;

import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.BuiltinFormats;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.util.LocaleUtil;
import org.apache.poi.xssf.streaming.SXSSFCell;
import org.apache.poi.xssf.streaming.SXSSFRow;
import org.apache.poi.xssf.streaming.SXSSFSheet;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Component;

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
import java.util.function.IntConsumer;
import java.util.stream.Collectors;

@Slf4j
@Component
public class ExcelFileCreator {
    public File createLargeFile(List<?> instances, String filename) throws Exception {
        return createLargeFile(instances, filename, null);
    }

    public File createLargeFile(List<?> instances, String filename, IntConsumer progressConsumer) throws Exception {
        File file = new File(filename);
        int rowWindowSize = 100;
        try (SXSSFWorkbook sxssfWorkbook = new SXSSFWorkbook(rowWindowSize);
             FileOutputStream outputStream = new FileOutputStream(file)){
            List<Locale> locales = Arrays.stream(Locale.getAvailableLocales()).filter(locale -> locale.getLanguage().equals("br")).collect(Collectors.toList());
            if (!locales.isEmpty()) {
                LocaleUtil.setUserLocale(locales.get(0));
            }

            if (instances.isEmpty()) {
                String errorMessage = "No content to create a file.";
                log.error(errorMessage);
                throw new RuntimeException(errorMessage);
            }

            Class<?> clazz = instances.get(0).getClass();
            if (!clazz.isAnnotationPresent(SheetName.class)) {
                String errorMessage = String.format("The class %s is not annotated with SheetName", clazz.getSimpleName());
                log.error(errorMessage);
                throw new RuntimeException(errorMessage);
            }

            SXSSFSheet sxssSheet = sxssfWorkbook.createSheet(clazz.getAnnotation(SheetName.class).name());
            createHeaderSXSSF(instances.get(0), sxssSheet, clazz);

            int total = instances.size();
            int lastReportedPercent = -1;
            log.info("[ExcelFileCreator] createLargeFile: total de linhas={}, progressConsumer={}", total, progressConsumer != null);
            for (int i = 0; i < total; i++) {
                SXSSFRow row = sxssSheet.createRow(i + 1);
                int cellNumber = 0;
                createColumnWithValueSXSSF(instances.get(i), clazz, row, cellNumber);
                if (progressConsumer != null && total > 0) {
                    int percent = Math.min(99, (int) ((i + 1) * 100L / total));
                    if (percent != lastReportedPercent) {
                        lastReportedPercent = percent;
                        log.debug("[ExcelFileCreator] linha {}/{} -> {}%", i + 1, total, percent);
                        progressConsumer.accept(percent);
                    }
                }
            }
            if (progressConsumer != null) {
                log.debug("[ExcelFileCreator] finalizando com 100%");
                progressConsumer.accept(100);
            }
            sxssfWorkbook.write(outputStream);
            return file;
        }
    }

    public File createFile(List<?> instances, String filename) throws Exception {
        File file = new File(filename);
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             FileOutputStream out = new FileOutputStream(file)) {
            List<Locale> locales = Arrays.stream(Locale.getAvailableLocales()).filter(locale -> locale.getLanguage().equals("br")).collect(Collectors.toList());
            if (!locales.isEmpty()) {
                LocaleUtil.setUserLocale(locales.get(0));
            }

            if (instances.isEmpty()) {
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

    private void createHeaderSXSSF(Object instance, SXSSFSheet sheet, Class<?> clazz) throws IllegalAccessException {
        SXSSFRow row = sheet.createRow(0);
        int cellNumber = 0;
        createColumnWithLabelSXSSF(instance, clazz, row, cellNumber);
    }

    private static int createColumnWithLabelSXSSF(Object instance, Class<?> clazz, SXSSFRow row, int cellNumber) throws IllegalAccessException {
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(SheetColumnName.class)) {
                if (field.getAnnotation(SheetColumnName.class).isChild()) {
                    Object innerObject = field.get(instance);
                    cellNumber = createColumnWithLabelSXSSF(innerObject, innerObject.getClass(), row, cellNumber);
                } else {
                    SXSSFCell cell = row.createCell(cellNumber++);
                    cell.setCellValue(field.getAnnotation(SheetColumnName.class).name());
                }
            }
        }
        return cellNumber;
    }

    private static int createColumnWithValueSXSSF(Object instance, Class<?> clazz, SXSSFRow row, int cellNumber)
            throws IllegalAccessException, ParseException, InvocationTargetException {
        for (Field field : clazz.getDeclaredFields()) {
            field.setAccessible(true);
            if (field.isAnnotationPresent(SheetColumnName.class)) {
                SheetColumnName annotation = field.getAnnotation(SheetColumnName.class);
                if (annotation.isChild() && field.get(instance) != null) {
                    Object innerObject = field.get(instance);
                    cellNumber = createColumnWithValueSXSSF(innerObject, innerObject.getClass(), row, cellNumber);
                } else {
                    SXSSFCell cell = row.createCell(cellNumber++);
                    setCellValueSXSSF(cell, field, instance, annotation.datePattern());
                }
            }
        }
        return cellNumber;
    }

    private static void setCellValueSXSSF(SXSSFCell cell, Field field, Object instance, String datePattern)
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
            cell.setCellStyle(createNumberCellStyleSXSSF(cell.getSheet().getWorkbook()));
            cell.setCellValue((Double) value);
        } else if (field.getType() == Long.class || field.getType() == long.class) {
            cell.setCellValue((Long) value);
        } else if (field.getType() == Integer.class || field.getType() == int.class) {
            cell.setCellValue((Integer) value);
        } else if (field.getType() == Date.class || field.getType() == LocalDate.class || field.getType() == LocalDateTime.class) {
            cell.setCellStyle(createDateCellStyleSXSSF(cell.getSheet().getWorkbook(), datePattern));
            cell.setCellValue(new SimpleDateFormat(datePattern).parse(value.toString()));
        } else {
            cell.setCellValue(value.toString());
        }
    }

    private static CellStyle createNumberCellStyleSXSSF(SXSSFWorkbook workbook) {
        CellStyle cellStyle = workbook.createCellStyle();
        cellStyle.setDataFormat((short) BuiltinFormats.getBuiltinFormat("0.00"));
        return cellStyle;
    }

    private static CellStyle createDateCellStyleSXSSF(SXSSFWorkbook workbook, String pattern) {
        CellStyle cellStyle = workbook.createCellStyle();
        CreationHelper createHelper = workbook.getCreationHelper();
        cellStyle.setDataFormat(
                createHelper.createDataFormat().getFormat(pattern));
        return cellStyle;
    }


}

package br.com.onebyone.auto4doc.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.NotFoundException;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.GlobalHistogramBinarizer;
import com.google.zxing.common.HybridBinarizer;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.pdmodel.graphics.PDXObject;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.ByteLookupTable;
import java.awt.image.LookupOp;
import java.awt.image.RescaleOp;
import java.io.File;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public final class BoletoPdfBarcodeExtractor {

    private static final float[] RENDER_DPIS_CROP = {300f, 400f, 600f, 900f};
    private static final float[] RENDER_DPIS_FULL = {300f, 400f, 600f};
    private static final double[] CROP_START_RATIOS = {0.50, 0.60, 0.70, 0.80};
    private static final int BARCODE_LENGTH = 44;

    private static final Pattern LINHA_DIGITAVEL = Pattern.compile(
            "\\d{5}\\.\\d{5}\\s\\d{5}\\.\\d{6}\\s\\d{5}\\.\\d{6}\\s\\d\\s\\d{14}"
    );
    private static final Pattern DIGITS_47 = Pattern.compile("\\d{47}");
    private static final Pattern DIGITS_44 = Pattern.compile("\\d{44}");

    private BoletoPdfBarcodeExtractor() {
    }

    public static Optional<String> extract(File pdfFile) {
        if (pdfFile == null || !pdfFile.exists() || pdfFile.length() == 0) {
            return Optional.empty();
        }

        String pdfName = pdfFile.getName();
        ExecutorService executor = Executors.newSingleThreadExecutor();

        try {
            Future<Optional<String>> future = executor.submit(() -> doExtract(pdfFile, pdfName));
            return future.get(60, TimeUnit.SECONDS); // timeout global de 60s
        } catch (TimeoutException e) {
            log.warn("Timeout global ao extrair codigo de barras do PDF {}, abortando", pdfName);
            return Optional.empty();
        } catch (Exception e) {
            log.warn("Falha ao extrair codigo de barras do PDF {}: {}", pdfName, e.getMessage());
            return Optional.empty();
        } finally {
            executor.shutdownNow();
        }
    }

    private static Optional<String> doExtract(File pdfFile, String pdfName) {
        try (PDDocument document = PDDocument.load(pdfFile)) {
            PDFRenderer renderer = new PDFRenderer(document);
            MultiFormatReader reader = createItfReader();
            int pageCount = document.getNumberOfPages();
            log.info("Extraindo codigo de barras do PDF {} ({} paginas)", pdfName, pageCount);

            for (int page = 0; page < pageCount; page++) {
                Optional<String> fromPage = tryPageStrategies(document, renderer, reader, pdfName, page);
                if (fromPage.isPresent()) return fromPage;
            }

            Optional<String> fromText = tryTextLayer(document, pdfName);
            if (fromText.isPresent()) return fromText;

            log.info("Leitura optica falhou no PDF {}", pdfName);
        } catch (Exception e) {
            log.warn("Falha ao extrair codigo de barras do PDF {}: {}", pdfName, e.getMessage());
        }
        return Optional.empty();
    }

    private static Optional<String> tryPageStrategies(PDDocument document, PDFRenderer renderer,
                                                      MultiFormatReader reader,
                                                      String pdfName, int page) {
        for (float dpi : RENDER_DPIS_CROP) {
            BufferedImage fullPage = renderPage(renderer, pdfName, page, dpi);
            if (fullPage == null) continue;

            for (double cropRatio : CROP_START_RATIOS) {
                BufferedImage cropped = cropBarcodeRegion(fullPage, cropRatio);
                Optional<String> fromCrop = tryZxingWithVariants(reader, cropped, pdfName, page,
                        "zxing-optical-crop", dpi, cropRatio, ImageVariant.CROP_VARIANTS);
                if (fromCrop.isPresent()) return fromCrop;
            }
        }

        for (float dpi : RENDER_DPIS_FULL) {
            BufferedImage fullPage = renderPage(renderer, pdfName, page, dpi);
            if (fullPage == null) continue;

            Optional<String> fromFull = tryZxingWithVariants(reader, fullPage, pdfName, page,
                    "zxing-optical-full", dpi, -1, ImageVariant.FULL_PAGE_VARIANTS);
            if (fromFull.isPresent()) return fromFull;
        }

        try {
            PDPage pdPage = document.getPage(page);
            return tryEmbeddedImages(pdPage, reader, pdfName, page);
        } catch (IOException e) {
            log.debug("Falha ao ler imagens embutidas no PDF {} pagina={}: {}", pdfName, page, e.getMessage());
        }
        return Optional.empty();
    }

    private static BufferedImage renderPage(PDFRenderer renderer, String pdfName, int page, float dpi) {
        try {
            return renderer.renderImageWithDPI(page, dpi, ImageType.GRAY);
        } catch (IOException e) {
            log.debug("Falha ao renderizar PDF {} pagina={} dpi={}: {}", pdfName, page, dpi, e.getMessage());
            return null;
        }
    }

    private static Optional<String> tryTextLayer(PDDocument document, String pdfName) throws IOException {
        PDFTextStripper stripper = new PDFTextStripper();
        String text = stripper.getText(document);
        if (text == null || text.isBlank()) return Optional.empty();

        Matcher linhaMatcher = LINHA_DIGITAVEL.matcher(text);
        while (linhaMatcher.find()) {
            Optional<String> barcode = toValidBarcode(linhaMatcher.group());
            if (barcode.isPresent()) {
                log.info("Codigo de barras encontrado no PDF {} estrategia=text-fallback linha-digitavel "
                                + "normalizado={} (leitura optica nao obteve resultado)",
                        pdfName, barcode.get());
                return barcode;
            }
        }

        Matcher digits47 = DIGITS_47.matcher(text);
        while (digits47.find()) {
            Optional<String> barcode = toValidBarcode(digits47.group());
            if (barcode.isPresent()) {
                log.info("Codigo de barras encontrado no PDF {} estrategia=text-fallback 47-digitos "
                                + "normalizado={} (leitura optica nao obteve resultado)",
                        pdfName, barcode.get());
                return barcode;
            }
        }

        Matcher digits44 = DIGITS_44.matcher(text);
        while (digits44.find()) {
            Optional<String> barcode = toValidBarcode(digits44.group());
            if (barcode.isPresent()) {
                log.info("Codigo de barras encontrado no PDF {} estrategia=text-fallback 44-digitos "
                                + "normalizado={} (leitura optica nao obteve resultado)",
                        pdfName, barcode.get());
                return barcode;
            }
        }

        return Optional.empty();
    }

    private static BufferedImage cropBarcodeRegion(BufferedImage page, double cropStartRatio) {
        int width = page.getWidth();
        int height = page.getHeight();
        int cropY = (int) (height * cropStartRatio);
        int cropHeight = height - cropY;
        if (cropHeight <= 0 || width <= 0) {
            return page;
        }
        return page.getSubimage(0, cropY, width, cropHeight);
    }

    private static Optional<String> tryEmbeddedImages(PDPage page, MultiFormatReader reader,
                                                      String pdfName, int pageIndex) throws IOException {
        PDResources resources = page.getResources();
        if (resources == null) {
            return Optional.empty();
        }

        for (COSName name : resources.getXObjectNames()) {
            PDXObject xObject = resources.getXObject(name);
            if (!(xObject instanceof PDImageXObject)) {
                continue;
            }
            BufferedImage image = ((PDImageXObject) xObject).getImage();
            if (image == null) {
                continue;
            }
            Optional<String> barcode = tryZxingWithVariants(reader, image, pdfName, pageIndex,
                    "zxing-optical-embedded", 0, -1, ImageVariant.FULL_PAGE_VARIANTS);
            if (barcode.isPresent()) {
                return barcode;
            }
        }
        return Optional.empty();
    }

    private static Optional<String> toValidBarcode(String raw) {
        String digits = BoletoBarcodeUtils.normalizeDigits(raw);
        if (digits.length() == BARCODE_LENGTH) {
            return Optional.of(digits);
        }
        if (digits.length() == 47) {
            return Optional.of(BoletoBarcodeUtils.toBarcode44(digits));
        }
        return Optional.empty();
    }

    private static MultiFormatReader createItfReader() {
        Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.POSSIBLE_FORMATS, java.util.Collections.singletonList(BarcodeFormat.ITF));
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        MultiFormatReader reader = new MultiFormatReader();
        reader.setHints(hints);
        return reader;
    }

    private static Optional<String> tryZxingWithVariants(MultiFormatReader reader, BufferedImage image,
                                                         String pdfFileName, int page, String strategy,
                                                         float dpi, double cropRatio,
                                                         ImageVariant[] variants) {
        for (ImageVariant variant : variants) {
            BufferedImage processed = variant.apply(image);
            if (processed == null) {
                continue;
            }

            for (BinarizerType binarizer : BinarizerType.values()) {
                Optional<String> barcode = decodeWithBinarizer(reader, processed, binarizer);
                if (barcode.isPresent()) {
                    String cropLabel = cropRatio >= 0 ? String.format("%.0f%%", cropRatio * 100) : "full";
                    log.info("Codigo de barras encontrado no PDF {} pagina={} estrategia={} crop={} dpi={} "
                                    + "variant={} binarizer={} normalizado={}",
                            pdfFileName, page, strategy, cropLabel, (int) dpi, variant.name(),
                            binarizer.name(), barcode.get());
                    return barcode;
                }
            }
        }
        return Optional.empty();
    }

    private static Optional<String> decodeWithBinarizer(MultiFormatReader reader, BufferedImage image,
                                                        BinarizerType binarizerType) {
        try {
            LuminanceSource source = new BufferedImageLuminanceSource(image);
            BinaryBitmap bitmap = binarizerType.createBitmap(source);
            Result result = reader.decode(bitmap);
            return toValidBarcode(result.getText());
        } catch (NotFoundException e) {
            return Optional.empty();
        } catch (Exception e) {
            log.debug("Falha ao decodificar com binarizer {}: {}", binarizerType.name(), e.getMessage());
            return Optional.empty();
        }
    }

    private static BufferedImage scaleImage(BufferedImage source, int factor) {
        int width = source.getWidth() * factor;
        int height = source.getHeight() * factor;
        if (width <= 0 || height <= 0) {
            return source;
        }
        BufferedImage scaled = new BufferedImage(width, height, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D graphics = scaled.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        graphics.drawImage(source, 0, 0, width, height, null);
        graphics.dispose();
        return scaled;
    }

    private static BufferedImage invertImage(BufferedImage source) {
        byte[] invertLookup = new byte[256];
        for (int i = 0; i < 256; i++) {
            invertLookup[i] = (byte) (255 - i);
        }
        BufferedImage inverted = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        new LookupOp(new ByteLookupTable(0, invertLookup), null).filter(source, inverted);
        return inverted;
    }

    private static BufferedImage enhanceContrast(BufferedImage source) {
        BufferedImage enhanced = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        new RescaleOp(1.5f, -30f, null).filter(source, enhanced);
        return enhanced;
    }

    private static String formatDpis(float[] dpis) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < dpis.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append((int) dpis[i]);
        }
        return sb.toString();
    }

    private enum BinarizerType {
        HYBRID(source -> new BinaryBitmap(new HybridBinarizer(source))),
        GLOBAL(source -> new BinaryBitmap(new GlobalHistogramBinarizer(source)));

        private final Function<LuminanceSource, BinaryBitmap> factory;

        BinarizerType(Function<LuminanceSource, BinaryBitmap> factory) {
            this.factory = factory;
        }

        BinaryBitmap createBitmap(LuminanceSource source) {
            return factory.apply(source);
        }
    }

    private enum ImageVariant {
        ORIGINAL(image -> image),
        UPSCALE_2X(image -> scaleImage(image, 2)),
        UPSCALE_3X(image -> scaleImage(image, 3)),
        INVERTED(BoletoPdfBarcodeExtractor::invertImage),
        CONTRAST(BoletoPdfBarcodeExtractor::enhanceContrast);

        private static final ImageVariant[] CROP_VARIANTS = {
                ORIGINAL, UPSCALE_2X, UPSCALE_3X, INVERTED, CONTRAST
        };
        private static final ImageVariant[] FULL_PAGE_VARIANTS = {
                ORIGINAL, UPSCALE_2X, CONTRAST
        };

        private final Function<BufferedImage, BufferedImage> transformer;

        ImageVariant(Function<BufferedImage, BufferedImage> transformer) {
            this.transformer = transformer;
        }

        BufferedImage apply(BufferedImage image) {
            return transformer.apply(image);
        }
    }
}

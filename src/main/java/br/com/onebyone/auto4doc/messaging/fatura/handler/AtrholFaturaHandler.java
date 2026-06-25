package br.com.onebyone.auto4doc.messaging.fatura.handler;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.messaging.fatura.dictionary.AtrholDictionary;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;


@Slf4j
public class AtrholFaturaHandler implements FornecedorHandler {

    private static final Pattern EMISSAO_EXTENSO_PATTERN = Pattern.compile("(\\d{2})\\s+de\\s+([a-zA-Z]+)\\s+de\\s+(\\d{4})");
    private static final Pattern DATE_NUMERIC_PATTERN = Pattern.compile("\\b\\d{2}/\\d{2}/\\d{4}\\b");
    private static final Pattern FATURA_NUMERO_PATTERN = Pattern.compile("^\\d{1,10}$");
    private static final Pattern FATURA_NUMERO_INLINE_PATTERN = Pattern.compile("\\b\\d{2,10}\\b");
    private static final Pattern ONLY_NUMBER_LINE_PATTERN = Pattern.compile("^\\s*(\\d{2,10})\\s*$");
    private static final Pattern INTEGER_ONLY_LINE_PATTERN = Pattern.compile("^\\s*\\d{1,10}\\s*$");
    private static final Pattern MONETARY_LINE_PATTERN = Pattern.compile(".*\\d+[.,]\\d+.*");
    private static final Pattern INSCR_CGC_CNPJ_PATTERN = Pattern.compile("(?i)inscr\\.?\\s*c\\.?g\\.?c[^\\d]{0,30}([0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4}-?[0-9]{2})");
    private static final Pattern CNPJ_CPF_LABEL_PATTERN = Pattern.compile("(?i)cnpj/cpf[^\\d]{0,15}([0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4}-?[0-9]{2})");

    @Override
    public boolean handle(List<String> content, FaturaEntity fatura, AgenteEntity fornecedor, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        String fornecedorId = extractFornecedorCnpj(content);
        fornecedor.setNome(AtrholDictionary.NOME_FORNECEDOR);
        fornecedor.setId(fornecedorId);
        fatura.setFornecedor(fornecedor.getId());

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (isDataEmissaoLine(normalizedContent)) {
                extractDataEmissao(content, i, normalizedContent, fatura, dateValidator, dateFormat);
                extractNumeroFatura(content, i, fatura, indexVisited);
                continue;
            }

            if (normalizedContent.equals(AtrholDictionary.VENCIMENTO) && labelVisited.add(AtrholDictionary.VENCIMENTO)) {
                int numberOfLines = i + 3;
                for (int line = i + 1; line <= numberOfLines && line < content.size(); line++) {
                    if (dateValidator.isValid(content.get(line))) {
                        fatura.setDataVencimento(LocalDate.parse(content.get(line), dateFormat));
                        indexVisited.add(line);
                        break;
                    }
                }
                continue;
            }

            if (normalizedContent.contains(AtrholDictionary.CLIENTE) && labelVisited.add(AtrholDictionary.CLIENTE)) {
                extractClienteNome(content, i, estabelecimento, indexVisited);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(AtrholDictionary.VALOR_TOTAL, normalizedContent) > THRESHOLD_COMPARISON
                    && labelVisited.add(AtrholDictionary.VALOR_TOTAL)) {
                if (i + 1 < content.size()) {
                    double value = convertValueToDouble(content.get(i + 1));
                    if (value > 0) {
                        fatura.setValorTotal(value);
                        indexVisited.add(i + 1);
                    }
                }
                continue;
            }

        }

        extractDuplicataValores(content, fatura);

        if (fatura.getDataVencimento() == null && fatura.getDataEmissao() != null) {
            for (int i = 0; i < content.size(); i++) {
                if (dateValidator.isValid(content.get(i))) {
                    LocalDate date = LocalDate.parse(content.get(i), dateFormat);
                    if (date.isAfter(fatura.getDataEmissao())) {
                        fatura.setDataVencimento(date);
                        break;
                    }
                }
            }
        }

        if (fatura.getNumeroFatura() == null) {
            String numeroByDuplicata = extractNumeroByDuplicataSection(content);
            if (numeroByDuplicata != null) {
                fatura.setNumeroFatura(numeroByDuplicata);
            }
        }

        if (estabelecimento.getNome() == null || isNameLikelyDocument(estabelecimento.getNome())) {
            String fallbackName = extractClienteNomeBySection(content);
            if (fallbackName != null) {
                estabelecimento.setNome(fallbackName);
            }
        }

        String clienteCnpj = extractClienteCnpjStrict(content);
        if (clienteCnpj != null) {
            estabelecimento.setId(clienteCnpj);
            fatura.setEstabelecimento(clienteCnpj);
        } else if (isFornecedorCnpj(fatura.getEstabelecimento())) {
            estabelecimento.setId(null);
            fatura.setEstabelecimento(null);
            log.warn("Athrol: CNPJ do cliente nao encontrado; removido CNPJ de filial/fornecedor incorreto");
        }

        boolean completa = fatura.getFornecedor() != null
                && fatura.getNumeroFatura() != null
                && fatura.getDataEmissao() != null
                && fatura.getDataVencimento() != null
                && fatura.getEstabelecimento() != null
                && fatura.getValorTotal() > 0;

        if (!completa) {
            log.warn("Athrol fatura incompleta: numero={}, emissao={}, vencimento={}, cliente={}, valor={}",
                    fatura.getNumeroFatura(), fatura.getDataEmissao(), fatura.getDataVencimento(),
                    fatura.getEstabelecimento(), fatura.getValorTotal());
        }

        return completa;
    }

    private void extractDuplicataValores(List<String> content, FaturaEntity fatura) {
        int duplicataIndex = -1;
        for (int i = 0; i < content.size(); i++) {
            if (normalizeString(content.get(i)).equals(AtrholDictionary.DUPLICATA)) {
                duplicataIndex = i;
                break;
            }
        }
        if (duplicataIndex < 0) {
            return;
        }

        int headerEnd = -1;
        boolean hasValorBrutoHeader = false;
        boolean hasDescontoHeader = false;
        for (int i = duplicataIndex + 1; i < content.size(); i++) {
            String normalized = normalizeString(content.get(i));
            if (TextSimilarityComparator.findSimilarity(AtrholDictionary.VALOR_BRUTO, normalized) > THRESHOLD_COMPARISON) {
                hasValorBrutoHeader = true;
            }
            if (TextSimilarityComparator.findSimilarity(AtrholDictionary.DESCONTO, normalized) > THRESHOLD_COMPARISON) {
                hasDescontoHeader = true;
            }
            if (normalized.contains(AtrholDictionary.CREDITO_EM_CONTA)) {
                headerEnd = i;
                break;
            }
        }
        if (headerEnd < 0 || !hasValorBrutoHeader || !hasDescontoHeader) {
            return;
        }

        int lineIndex = headerEnd + 1;
        while (lineIndex < content.size() && isIntegerOnlyLine(content.get(lineIndex))) {
            lineIndex++;
        }

        List<Double> monetaryValues = new ArrayList<>();
        while (lineIndex < content.size() && monetaryValues.size() < 2) {
            String line = content.get(lineIndex).trim();
            if (line.isBlank()) {
                lineIndex++;
                continue;
            }
            if (isDuplicataDataEnd(line)) {
                break;
            }
            if (DATE_NUMERIC_PATTERN.matcher(line).matches()) {
                break;
            }
            if (isIntegerOnlyLine(line)) {
                lineIndex++;
                continue;
            }
            if (isMonetaryLine(line)) {
                monetaryValues.add(convertValueToDouble(line));
            } else if (!monetaryValues.isEmpty()) {
                break;
            }
            lineIndex++;
        }

        if (!monetaryValues.isEmpty()) {
            fatura.setValorBruto(monetaryValues.get(0));
        }
        if (monetaryValues.size() >= 2) {
            fatura.setDesconto(monetaryValues.get(1));
        }
    }

    private boolean isIntegerOnlyLine(String line) {
        return line != null && INTEGER_ONLY_LINE_PATTERN.matcher(line.trim()).matches();
    }

    private boolean isMonetaryLine(String line) {
        return line != null && MONETARY_LINE_PATTERN.matcher(line).matches();
    }

    private boolean isDuplicataDataEnd(String line) {
        String normalized = normalizeString(line);
        return normalized.startsWith("filial:")
                || normalized.startsWith(AtrholDictionary.CLIENTE);
    }

    private boolean isDataEmissaoLine(String normalizedContent) {
        return normalizedContent.contains(AtrholDictionary.DATA_EMISSAO)
                || TextSimilarityComparator.findSimilarity(AtrholDictionary.DATA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON;
    }

    private void extractDataEmissao(List<String> content,
                                    int index,
                                    String normalizedContent,
                                    FaturaEntity fatura,
                                    DateValidatorUsingDateTimeFormatter dateValidator,
                                    DateTimeFormatter dateFormat) {
        if (fatura.getDataEmissao() != null) {
            return;
        }

        Matcher extenso = EMISSAO_EXTENSO_PATTERN.matcher(normalizedContent);
        if (extenso.find()) {
            fatura.setDataEmissao(parseDateByMonthName(extenso.group(1), extenso.group(2), extenso.group(3)));
            return;
        }

        Matcher numericOnLine = DATE_NUMERIC_PATTERN.matcher(content.get(index));
        if (numericOnLine.find() && dateValidator.isValid(numericOnLine.group())) {
            fatura.setDataEmissao(LocalDate.parse(numericOnLine.group(), dateFormat));
            return;
        }

        for (int line = index + 1; line <= index + 3 && line < content.size(); line++) {
            String candidate = content.get(line);
            Matcher extensoNext = EMISSAO_EXTENSO_PATTERN.matcher(normalizeString(candidate));
            if (extensoNext.find()) {
                fatura.setDataEmissao(parseDateByMonthName(extensoNext.group(1), extensoNext.group(2), extensoNext.group(3)));
                return;
            }
            if (dateValidator.isValid(candidate)) {
                fatura.setDataEmissao(LocalDate.parse(candidate, dateFormat));
                return;
            }
        }
    }

    private void extractNumeroFatura(List<String> content, int index, FaturaEntity fatura, Set<Integer> indexVisited) {
        if (fatura.getNumeroFatura() != null) {
            return;
        }

        int[] offsets = {-1, 1, 2, 3};
        for (int offset : offsets) {
            int line = index + offset;
            if (line < 0 || line >= content.size()) {
                continue;
            }
            String candidate = content.get(line).trim().split("\\s+")[0];
            if (FATURA_NUMERO_PATTERN.matcher(candidate).matches()) {
                fatura.setNumeroFatura(candidate);
                indexVisited.add(line);
                return;
            }
        }
    }

    private String extractNumeroByDuplicataSection(List<String> content) {
        String numeroByHeader = extractNumeroAfterDuplicataHeader(content);
        if (numeroByHeader != null) {
            return numeroByHeader;
        }

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!normalizedContent.contains(AtrholDictionary.CREDITO_EM_CONTA)
                    && !normalizedContent.equals(AtrholDictionary.NUMERO)
                    && !normalizedContent.equals(AtrholDictionary.FATURA)) {
                continue;
            }

            Matcher onlyNumberMatcher = ONLY_NUMBER_LINE_PATTERN.matcher(content.get(i));
            if (onlyNumberMatcher.matches() && isPossibleNumeroFatura(onlyNumberMatcher.group(1))) {
                return onlyNumberMatcher.group(1);
            }

            if (i + 1 < content.size()) {
                Matcher nextLineOnlyNumberMatcher = ONLY_NUMBER_LINE_PATTERN.matcher(content.get(i + 1));
                if (nextLineOnlyNumberMatcher.matches() && isPossibleNumeroFatura(nextLineOnlyNumberMatcher.group(1))) {
                    return nextLineOnlyNumberMatcher.group(1);
                }
            }

            Matcher inlineMatcher = FATURA_NUMERO_INLINE_PATTERN.matcher(content.get(i));
            if (inlineMatcher.find()) {
                String candidate = inlineMatcher.group();
                if (isPossibleNumeroFatura(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private String extractNumeroAfterDuplicataHeader(List<String> content) {
        for (int i = 0; i < content.size(); i++) {
            String normalizedLine = normalizeString(content.get(i));
            if (!normalizedLine.equals(AtrholDictionary.NUMERO)) {
                continue;
            }

            boolean hasParcela = false;
            boolean hasVencimento = false;
            boolean hasFatura = false;
            boolean hasCreditoConta = false;

            for (int line = i; line <= Math.min(content.size() - 1, i + 10); line++) {
                String normalizedCurrent = normalizeString(content.get(line));
                hasParcela = hasParcela || normalizedCurrent.equals(AtrholDictionary.PARCELA);
                hasVencimento = hasVencimento || normalizedCurrent.equals(AtrholDictionary.VENCIMENTO);
                hasFatura = hasFatura || normalizedCurrent.equals(AtrholDictionary.FATURA);
                hasCreditoConta = hasCreditoConta || normalizedCurrent.contains(AtrholDictionary.CREDITO_EM_CONTA);
            }

            if (!(hasParcela && hasVencimento && hasFatura && hasCreditoConta)) {
                continue;
            }

            for (int line = i; line <= Math.min(content.size() - 1, i + 14); line++) {
                Matcher onlyNumberMatcher = ONLY_NUMBER_LINE_PATTERN.matcher(content.get(line));
                if (onlyNumberMatcher.matches()) {
                    String candidate = onlyNumberMatcher.group(1);
                    if (isPossibleNumeroFatura(candidate)) {
                        return candidate;
                    }
                }
            }
        }
        return null;
    }

    private void extractClienteNome(List<String> content, int index, EstabelecimentoEntity estabelecimento, Set<Integer> indexVisited) {
        String linhaCliente = content.get(index);
        String nomeMesmaLinha = extractAfterLabel(linhaCliente, AtrholDictionary.CLIENTE_LABEL);
        if (isPossibleClientName(nomeMesmaLinha)) {
            estabelecimento.setNome(nomeMesmaLinha);
            return;
        }

        for (int line = index + 1; line <= Math.min(content.size() - 1, index + 4); line++) {
            String candidate = content.get(line).trim();
            if (isPossibleClientName(candidate)) {
                estabelecimento.setNome(candidate);
                indexVisited.add(line);
                return;
            }
        }
    }

    private String extractClienteNomeBySection(List<String> content) {
        for (int i = 0; i < content.size(); i++) {
            String normalized = normalizeString(content.get(i));
            if (!normalized.contains(AtrholDictionary.CLIENTE)) {
                continue;
            }

            String nomeMesmaLinha = extractAfterLabel(content.get(i), AtrholDictionary.CLIENTE_LABEL);
            if (isPossibleClientName(nomeMesmaLinha)) {
                return nomeMesmaLinha;
            }

            for (int line = i + 1; line <= Math.min(content.size() - 1, i + 4); line++) {
                String candidate = content.get(line).trim();
                if (isPossibleClientName(candidate)) {
                    return candidate;
                }
            }
        }
        return null;
    }

    private String extractAfterLabel(String source, String label) {
        if (source == null) {
            return null;
        }
        int labelIndex = source.toUpperCase(Locale.ROOT).indexOf(label.toUpperCase(Locale.ROOT));
        if (labelIndex < 0) {
            return null;
        }
        String result = source.substring(labelIndex + label.length()).trim();
        return result.isBlank() ? null : result;
    }

    private boolean isPossibleClientName(String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return false;
        }
        String normalized = normalizeString(candidate);
        if (normalized.startsWith("endereco") || normalized.startsWith("municipio")
                || normalized.startsWith("estado") || normalized.startsWith("cep")
                || normalized.contains("inscr") || normalized.contains("cnpj")) {
            return false;
        }
        return !isNameLikelyDocument(candidate);
    }

    private boolean isNameLikelyDocument(String value) {
        if (value == null) {
            return false;
        }
        String digits = value.replaceAll("[^0-9]", "");
        return digits.length() == 11 || digits.length() == 14;
    }

    private String extractClienteCnpjStrict(List<String> content) {
        for (String line : content) {
            String cnpj = extractCnpjByPattern(line, INSCR_CGC_CNPJ_PATTERN);
            if (isValidClienteCnpj(cnpj)) {
                return cnpj;
            }
        }

        for (String line : content) {
            String cnpj = extractCnpjByPattern(line, CNPJ_CPF_LABEL_PATTERN);
            if (isValidClienteCnpj(cnpj)) {
                return cnpj;
            }
        }

        return null;
    }

    private String extractCnpjByPattern(String line, Pattern pattern) {
        if (line == null || line.isBlank()) {
            return null;
        }
        Matcher matcher = pattern.matcher(line);
        if (!matcher.find()) {
            return null;
        }
        return getCnpj(matcher.group(1));
    }

    private boolean isValidClienteCnpj(String cnpj) {
        return cnpj != null && !isFornecedorCnpj(cnpj);
    }

    private String extractFornecedorCnpj(List<String> content) {
        String matrizFallback = AtrholDictionary.CNPJ_FORNECEDOR.replaceAll("[^0-9]", "");

        for (String line : content) {
            String normalized = normalizeString(line);
            if (!normalized.contains(AtrholDictionary.MATRIZ)) {
                continue;
            }
            String cnpj = getCnpj(line);
            if (isFornecedorCnpj(cnpj)) {
                return cnpj;
            }
        }

        for (String line : content) {
            String cnpj = getCnpj(line);
            if (matrizFallback.equals(cnpj)) {
                return cnpj;
            }
        }

        for (String line : content) {
            String cnpj = getCnpj(line);
            if (cnpj != null && cnpj.endsWith(AtrholDictionary.CNPJ_FORNECEDOR_MATRIZ_SUFFIX)) {
                return cnpj;
            }
        }

        return matrizFallback;
    }

    private boolean isFornecedorCnpj(String cnpj) {
        if (cnpj == null) {
            return false;
        }
        return cnpj.replaceAll("[^0-9]", "").startsWith(AtrholDictionary.CNPJ_FORNECEDOR_ROOT);
    }

    private boolean isPossibleNumeroFatura(String candidate) {
        if (!FATURA_NUMERO_PATTERN.matcher(candidate).matches()) {
            return false;
        }
        if (candidate.length() == 1) {
            return false;
        }
        // Ignore years and obvious date fragments from OCR noise.
        if (candidate.length() == 4 && (candidate.startsWith("19") || candidate.startsWith("20"))) {
            return false;
        }
        return true;
    }

    private LocalDate parseDateByMonthName(String day, String monthName, String year) {
        try {
            String normalizedMonth = monthName.toLowerCase(Locale.ROOT).trim();
            int month;
            switch (normalizedMonth) {
                case "janeiro":
                    month = 1;
                    break;
                case "fevereiro":
                    month = 2;
                    break;
                case "marco":
                    month = 3;
                    break;
                case "abril":
                    month = 4;
                    break;
                case "maio":
                    month = 5;
                    break;
                case "junho":
                    month = 6;
                    break;
                case "julho":
                    month = 7;
                    break;
                case "agosto":
                    month = 8;
                    break;
                case "setembro":
                    month = 9;
                    break;
                case "outubro":
                    month = 10;
                    break;
                case "novembro":
                    month = 11;
                    break;
                case "dezembro":
                    month = 12;
                    break;
                default:
                    throw new IllegalArgumentException("Mes invalido: " + monthName);
            }
            return LocalDate.of(Integer.parseInt(year), month, Integer.parseInt(day));
        } catch (Exception e) {
            log.warn("Falha ao parsear data por extenso: {} {} {}", day, monthName, year);
            return null;
        }
    }
}

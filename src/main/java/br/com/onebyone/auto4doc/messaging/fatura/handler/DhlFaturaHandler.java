package br.com.onebyone.auto4doc.messaging.fatura.handler;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.FaturaEntity;
import br.com.onebyone.auto4doc.messaging.fatura.dictionary.DhlDictionary;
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
public class DhlFaturaHandler implements FornecedorHandler {

    private static final int HEADER_SCAN_LINES = 25;
    private static final Pattern INVOICE_NUMBER_PATTERN = Pattern.compile("^\\s*(\\d{10})\\s*$");
    private static final Pattern INVOICE_NUMBER_INLINE_PATTERN = Pattern.compile("\\b(\\d{10})\\b");
    private static final Pattern DATE_PATTERN = Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b");
    private static final Pattern DADOS_FORNECEDOR_CNPJ_PATTERN = Pattern.compile("(?i)dados\\s+fornecedor[^\\d]{0,80}([0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4}-?[0-9]{2})");
    private static final Pattern CLIENTE_CNPJ_PATTERN = Pattern.compile("(?i)cnpj:?\\s*([0-9]{2}[.,][0-9]{3}[.,][0-9]{3}/[0-9]{4}-?[0-9]{2})");
    private static final Pattern MONETARY_LINE_PATTERN = Pattern.compile(".*\\d+[.,]\\d+.*");

    @Override
    public boolean handle(List<String> content, FaturaEntity fatura, AgenteEntity fornecedor, EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        String fornecedorId = extractFornecedorCnpj(content);
        fornecedor.setNome(DhlDictionary.NOME_FORNECEDOR);
        fornecedor.setId(fornecedorId);
        fatura.setFornecedor(fornecedor.getId());

        // Otimização: Pré-normaliza o cabeçalho para evitar múltiplas chamadas a normalizeString
        int headerLimit = Math.min(content.size(), HEADER_SCAN_LINES);
        String[] normalizedHeader = new String[headerLimit];
        for (int i = 0; i < headerLimit; i++) {
            normalizedHeader[i] = normalizeString(content.get(i));
        }

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = (i < headerLimit) ? normalizedHeader[i] : normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (normalizedContent.startsWith(DhlDictionary.DOCUMENTO_FORNECEDOR)
                && labelVisited.add(DhlDictionary.DOCUMENTO_FORNECEDOR)) {
                extractNumeroFaturaNearLine(content, i, fatura, indexVisited);
                continue;
            }

            if (normalizedContent.equals(DhlDictionary.DOCUMENTO)
                && labelVisited.add(DhlDictionary.DOCUMENTO)) {
                extractNumeroFaturaNearLine(content, i, fatura, indexVisited);
                continue;
            }

            // Otimização: evita calcular similaridade (operação cara) se o rótulo já foi visitado
            if (!labelVisited.contains(DhlDictionary.TOTAL)
                && TextSimilarityComparator.findSimilarity(DhlDictionary.TOTAL, normalizedContent) > THRESHOLD_COMPARISON
                && labelVisited.add(DhlDictionary.TOTAL)) {
                extractValorTotalNearLine(content, i, fatura, indexVisited);
                continue;
            }
        }

        if (fatura.getNumeroFatura() == null) {
            fatura.setNumeroFatura(extractNumeroFaturaFromHeader(normalizedHeader, content));
        }

        if (fatura.getDataEmissao() == null || fatura.getDataVencimento() == null) {
            extractDatasFromHeader(normalizedHeader, content, fatura, dateValidator, dateFormat);
        }

        if (fatura.getValorTotal() <= 0) {
            fatura.setValorTotal(extractValorTotalFromHeader(normalizedHeader, content));
        }

        // Unifica a extração de CNPJ e Nome do cliente em uma única passagem pelo cabeçalho
        extractClienteInfo(normalizedHeader, content, fatura, estabelecimento);

        extractValorBrutoEDesconto(content, fatura);

        if (fatura.getValorBruto() == null) {
            fatura.setValorBruto(0d);
        }

        if (fatura.getDesconto() == null) {
            fatura.setDesconto(0d);
        }

        boolean completa = fatura.getFornecedor() != null
                           && fatura.getNumeroFatura() != null
                           && fatura.getDataEmissao() != null
                           && fatura.getDataVencimento() != null
                           && fatura.getEstabelecimento() != null
                           && fatura.getValorTotal() > 0;

        if (!completa) {
            log.warn("DHL fatura incompleta: numero={}, emissao={}, vencimento={}, cliente={}, valor={}",
                    fatura.getNumeroFatura(), fatura.getDataEmissao(), fatura.getDataVencimento(),
                    fatura.getEstabelecimento(), fatura.getValorTotal());
        }

        return completa;
    }

    private void extractValorBrutoEDesconto(List<String> content, FaturaEntity fatura) {
        int searchLimit = resolveHeaderSummaryLimit(content);

        for (int i = 0; i < searchLimit; i++) {
            String normalized = normalizeString(content.get(i));

            if (fatura.getValorBruto() == null
                    && TextSimilarityComparator.findSimilarity(DhlDictionary.VALOR_BRUTO, normalized) > THRESHOLD_COMPARISON) {
                Double value = extractValorNearLine(content, i);
                if (value != null) {
                    fatura.setValorBruto(value);
                }
            }

            if (fatura.getDesconto() == null
                    && TextSimilarityComparator.findSimilarity(DhlDictionary.DESCONTO, normalized) > THRESHOLD_COMPARISON) {
                Double value = extractValorNearLine(content, i);
                if (value != null) {
                    fatura.setDesconto(value);
                }
            }
        }
    }

    private int resolveHeaderSummaryLimit(List<String> content) {
        for (int i = 0; i < content.size(); i++) {
            if (normalizeString(content.get(i)).equals(DhlDictionary.DOCUMENTO)) {
                return i;
            }
        }
        return Math.min(content.size(), HEADER_SCAN_LINES);
    }

    private Double extractValorNearLine(List<String> content, int index) {
        for (int line = index + 1; line <= Math.min(content.size() - 1, index + 4); line++) {
            double value = extractValorFromLine(content.get(line));
            if (value > 0 || isMonetaryLine(content.get(line))) {
                return value;
            }
        }
        return null;
    }

    private boolean isMonetaryLine(String line) {
        return line != null && MONETARY_LINE_PATTERN.matcher(line).matches();
    }

    private void extractNumeroFaturaNearLine(List<String> content, int index, FaturaEntity fatura, Set<Integer> indexVisited) {
        if (fatura.getNumeroFatura() != null) {
            return;
        }
        for (int line = index; line <= Math.min(content.size() - 1, index + 6); line++) {
            String numero = extractNumeroFromLine(content.get(line));
            if (numero != null) {
                fatura.setNumeroFatura(numero);
                indexVisited.add(line);
                return;
            }
        }
    }

    private String extractNumeroFaturaFromHeader(String[] normalizedHeader, List<String> content) {
        for (int i = 0; i < normalizedHeader.length; i++) {
            if (normalizedHeader[i].contains(DhlDictionary.EXPRESS)) {
                for (int line = i + 1; line <= Math.min(normalizedHeader.length - 1, i + 3); line++) {
                    String numero = extractNumeroFromLine(content.get(line));
                    if (numero != null) {
                        return numero;
                    }
                }
            }
        }

        for (int i = 0; i < normalizedHeader.length; i++) {
            String numero = extractNumeroFromLine(content.get(i));
            if (numero != null) {
                return numero;
            }
        }
        return null;
    }

    private String extractNumeroFromLine(String line) {
        if (line == null || line.isBlank()) {
            return null;
        }
        Matcher exact = INVOICE_NUMBER_PATTERN.matcher(line);
        if (exact.matches()) {
            return exact.group(1);
        }

        // Correção de bug: inline.matches() exigia que a linha inteira fosse o número.
        // O correto para buscar "inline" é inline.find()
        Matcher inline = INVOICE_NUMBER_INLINE_PATTERN.matcher(line);
        if (inline.find()) {
            return inline.group(1);
        }
        return null;
    }

    private void extractDatasFromHeader(String[] normalizedHeader, List<String> content,
                                        FaturaEntity fatura,
                                        DateValidatorUsingDateTimeFormatter dateValidator,
                                        DateTimeFormatter dateFormat) {
        List<LocalDate> dates = new ArrayList<>();

        for (int i = 0; i < normalizedHeader.length; i++) {
            String normalized = normalizedHeader[i];
            if (normalized.equals(DhlDictionary.DOCUMENTO)) {
                break;
            }
            if (TextSimilarityComparator.findSimilarity(DhlDictionary.TOTAL_BRL, normalized) > THRESHOLD_COMPARISON) {
                break;
            }

            Matcher matcher = DATE_PATTERN.matcher(content.get(i));
            while (matcher.find()) {
                String candidate = matcher.group(1);
                if (dateValidator.isValid(candidate)) {
                    dates.add(LocalDate.parse(candidate, dateFormat));
                }
            }
        }

        if (dates.isEmpty()) {
            return;
        }
        if (fatura.getDataEmissao() == null) {
            fatura.setDataEmissao(dates.get(0));
        }
        if (fatura.getDataVencimento() == null) {
            fatura.setDataVencimento(dates.size() > 1 ? dates.get(1) : dates.get(0));
        }
    }

    private void extractValorTotalNearLine(List<String> content, int index, FaturaEntity fatura, Set<Integer> indexVisited) {
        for (int line = index; line <= Math.min(content.size() - 1, index + 4); line++) {
            double value = extractValorFromLine(content.get(line));
            if (value > 0) {
                fatura.setValorTotal(value);
                indexVisited.add(line);
                return;
            }
        }
    }

    private double extractValorTotalFromHeader(String[] normalizedHeader, List<String> content) {
        for (int i = 0; i < normalizedHeader.length; i++) {
            if (normalizedHeader[i].contains(DhlDictionary.FATURA)) {
                break;
            }
            double value = extractValorFromLine(content.get(i));
            if (value > 0) {
                return value;
            }
        }
        return 0;
    }

    private double extractValorFromLine(String line) {
        if (line == null || line.isBlank()) {
            return 0;
        }
        if (line.toLowerCase(Locale.ROOT).contains("r$") || isMonetaryLine(line)) {
            return convertValueToDouble(line);
        }
        return 0;
    }

    private String extractFornecedorCnpj(List<String> content) {
        for (String line : content) {
            Matcher matcher = DADOS_FORNECEDOR_CNPJ_PATTERN.matcher(line);
            if (matcher.find()) {
                String cnpj = getCnpj(matcher.group(1));
                if (cnpj != null) {
                    return cnpj;
                }
            }
        }

        int headerLimit = Math.min(content.size(), HEADER_SCAN_LINES);
        for (int i = 0; i < headerLimit; i++) {
            String normalized = normalizeString(content.get(i));
            if (!normalized.contains(DhlDictionary.DADOS_FORNECEDOR)
                && !normalized.contains(DhlDictionary.FORNECEDOR)) {
                continue;
            }
            String cnpj = getCnpj(content.get(i));
            if (isFornecedorCnpj(cnpj)) {
                return cnpj;
            }
        }

        return DhlDictionary.CNPJ_FORNECEDOR.replaceAll("[^0-9]", "");
    }

    // Unifica extractClienteCnpjStrict e extractClienteNomeFromHeader
    private void extractClienteInfo(String[] normalizedHeader, List<String> content, FaturaEntity fatura, EstabelecimentoEntity estabelecimento) {
        boolean cnpjFound = false;
        boolean nomeFound = (estabelecimento.getNome() != null && !estabelecimento.getNome().isBlank());

        for (int i = 0; i < normalizedHeader.length; i++) {
            if (cnpjFound && nomeFound) break; // Otimização: para o loop assim que ambos os dados são extraídos

            String normalized = normalizedHeader[i];
            if (!isClienteLine(normalized)) {
                continue;
            }

            String line = content.get(i);

            if (!cnpjFound) {
                Matcher matcher = CLIENTE_CNPJ_PATTERN.matcher(line);
                if (matcher.find()) {
                    String cnpj = getCnpj(matcher.group(1));
                    if (isValidClienteCnpj(cnpj)) {
                        estabelecimento.setId(cnpj);
                        fatura.setEstabelecimento(cnpj);
                        cnpjFound = true;
                    }
                }
            }

            if (!nomeFound) {
                int cnpjIndex = line.toUpperCase(Locale.ROOT).indexOf("CNPJ");
                if (cnpjIndex > 0) {
                    String nome = line.substring(0, cnpjIndex).trim().replaceAll(":\\s*$", "");
                    if (!nome.isBlank()) {
                        estabelecimento.setNome(nome);
                        nomeFound = true;
                    }
                }
            }
        }
    }

    private boolean isClienteLine(String normalized) {
        return (normalized.contains(DhlDictionary.CLIENTE_FABRICA) || normalized.contains(DhlDictionary.CLIENTE_CBL))
               && normalized.contains(DhlDictionary.CNPJ_CLIENTE)
               && !normalized.contains(DhlDictionary.DADOS_FORNECEDOR);
    }

    private boolean isValidClienteCnpj(String cnpj) {
        return cnpj != null && !isFornecedorCnpj(cnpj);
    }

    private boolean isFornecedorCnpj(String cnpj) {
        if (cnpj == null) {
            return false;
        }
        return cnpj.replaceAll("[^0-9]", "").startsWith(DhlDictionary.CNPJ_FORNECEDOR_ROOT);
    }
}
package br.com.onebyone.auto4doc.messaging.notaCobranca.handler;

import br.com.onebyone.auto4doc.db.entity.AgenteEntity;
import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaEntity;
import br.com.onebyone.auto4doc.db.entity.NotaCobrancaItemEntity;
import br.com.onebyone.auto4doc.messaging.notaCobranca.dictionary.TopicoDictionary;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.model.ConvertValues.normalizeString;

@Slf4j
public class TopicoNotaCobrancaHandler implements FornecedorNotaCobrancaHandler {

    private static final int NEAR_LINE_SCAN = 6;
    private static final Pattern NUMERO_NOTA_PATTERN = Pattern.compile("(?i)no:?\\s*(\\d{6,12})");
    private static final Pattern DEP_IDENTIFICADO_PATTERN = Pattern.compile("(?i)dep\\.?\\s*identificado:?\\s*(\\d+)");
    private static final Pattern DATE_PATTERN = Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{4})\\b");
    private static final Pattern DATE_SHORT_PATTERN = Pattern.compile("\\b(\\d{2}/\\d{2}/\\d{2})\\b");
    private static final Pattern PEDIDO_CLIENTE_PATTERN = Pattern.compile("(?i)ped\\.?\\s*cliente:?\\s*([\\w/_-]+)");
    private static final Pattern PERIODO_INICIAL_PATTERN = Pattern.compile("(?i)per\\.?\\s*inicial:?\\s*(\\d{2}/\\d{2}/\\d{2,4})");
    private static final Pattern PERIODO_FINAL_PATTERN = Pattern.compile("(?i)per\\.?\\s*final:?\\s*(\\d{2}/\\d{2}/\\d{2,4})");
    private static final Pattern CONTRATO_INLINE_PATTERN = Pattern.compile("(?i)contrato:?\\s*(\\d+)");
    private static final Pattern ITEM_LINE_INLINE_PATTERN = Pattern.compile(
            "^(\\d{3})\\s+(.+?)\\s+(\\d{1,3}[.,]\\d{3,6})\\s+([\\d.,]+)\\s+([\\d.,]+)\\s*$"
    );
    private static final Pattern ITEM_START_PATTERN = Pattern.compile("^(\\d{3})\\s+(.+)$");
    private static final Pattern RAZAO_SOCIAL_INLINE_PATTERN = Pattern.compile("(?i)nome/razao\\s*soc\\.?:?\\s*\\d*\\s*-\\s*(.+)");
    private static final Pattern RAZAO_SOCIAL_NEXT_LINE_PATTERN = Pattern.compile("^\\d+\\s*-\\s*(.+)$");
    private static final Pattern MONEY_LINE_PATTERN = Pattern.compile("^[\\d.,]+$");

    @Override
    public boolean handle(List<String> content,
                          NotaCobrancaEntity nota,
                          List<NotaCobrancaItemEntity> itens,
                          AgenteEntity fornecedor,
                          EstabelecimentoEntity estabelecimento) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        DateValidatorUsingDateTimeFormatter dateValidator = new DateValidatorUsingDateTimeFormatter(dateFormat);

        String fullText = String.join("\n", content);

        fornecedor.setNome(TopicoDictionary.NOME_FORNECEDOR);
        String fornecedorCnpj = extractFornecedorCnpj(content);
        if (fornecedorCnpj == null) {
            return false;
        }
        fornecedor.setId(fornecedorCnpj);
        nota.setFornecedor(fornecedor.getId());

        extractNumeroNota(fullText, nota);
        extractDatas(content, nota, dateValidator, dateFormat);
        extractCliente(content, estabelecimento);
        extractValorTotal(content, nota);
        extractOutrasInformacoes(content, fullText, nota, dateFormat);
        extractItens(content, itens);

        nota.setEstabelecimento(estabelecimento.getId());

        boolean completa = nota.getFornecedor() != null
                && nota.getNumeroNota() != null
                && nota.getDataEmissao() != null
                && nota.getDataVencimento() != null
                && nota.getEstabelecimento() != null
                && nota.getValorTotal() > 0;

        log.info("Nota Cobranca OCR TOPICO completa={} fornecedor={} numero={} cliente={} valor={} itens={}",
                completa, nota.getFornecedor(), nota.getNumeroNota(), nota.getEstabelecimento(),
                nota.getValorTotal(), itens.size());
        return completa;
    }

    private String extractFornecedorCnpj(List<String> content) {
        int limit = Math.min(content.size(), 20);
        for (int i = 0; i < limit; i++) {
            String cnpj = getCnpj(content.get(i));
            if (cnpj != null && cnpj.length() == 14) {
                return cnpj;
            }
        }
        return null;
    }

    private void extractNumeroNota(String fullText, NotaCobrancaEntity nota) {
        Matcher matcher = NUMERO_NOTA_PATTERN.matcher(fullText);
        if (matcher.find()) {
            nota.setNumeroNota(matcher.group(1).replaceFirst("^0+(?!$)", ""));
            return;
        }
        matcher = DEP_IDENTIFICADO_PATTERN.matcher(fullText);
        if (matcher.find()) {
            nota.setNumeroNota(matcher.group(1));
        }
    }

    private void extractDatas(List<String> content,
                              NotaCobrancaEntity nota,
                              DateValidatorUsingDateTimeFormatter dateValidator,
                              DateTimeFormatter dateFormat) {
        boolean emissaoFound = false;
        boolean vencimentoFound = false;

        for (int i = 0; i < content.size(); i++) {
            String normalized = normalizeString(content.get(i));

            if (!emissaoFound && normalized.contains(TopicoDictionary.DATA_EMISSAO)) {
                LocalDate date = findDateNearLine(content, i, dateValidator, dateFormat);
                if (date != null) {
                    nota.setDataEmissao(date);
                    emissaoFound = true;
                }
            }

            if (!vencimentoFound && normalized.contains(TopicoDictionary.DATA_VENCIMENTO)) {
                LocalDate date = findDateNearLine(content, i, dateValidator, dateFormat);
                if (date != null) {
                    nota.setDataVencimento(date);
                    vencimentoFound = true;
                }
            }
        }

        if (!emissaoFound || !vencimentoFound) {
            List<LocalDate> dates = collectDates(content, dateValidator, dateFormat);
            if (!emissaoFound && !dates.isEmpty()) {
                nota.setDataEmissao(dates.get(0));
            }
            if (!vencimentoFound && dates.size() >= 2) {
                nota.setDataVencimento(dates.get(1));
            }
        }
    }

    private List<LocalDate> collectDates(List<String> content,
                                         DateValidatorUsingDateTimeFormatter dateValidator,
                                         DateTimeFormatter dateFormat) {
        List<LocalDate> dates = new ArrayList<>();
        for (String line : content) {
            Matcher m = DATE_PATTERN.matcher(line);
            while (m.find()) {
                String candidate = m.group(1);
                if (dateValidator.isValid(candidate)) {
                    dates.add(LocalDate.parse(candidate, dateFormat));
                }
            }
        }
        return dates;
    }

    private LocalDate findDateNearLine(List<String> content,
                                       int index,
                                       DateValidatorUsingDateTimeFormatter dateValidator,
                                       DateTimeFormatter dateFormat) {
        int end = Math.min(content.size(), index + NEAR_LINE_SCAN);
        for (int i = index; i < end; i++) {
            Matcher m = DATE_PATTERN.matcher(content.get(i));
            while (m.find()) {
                String candidate = m.group(1);
                if (dateValidator.isValid(candidate)) {
                    return LocalDate.parse(candidate, dateFormat);
                }
            }
        }
        return null;
    }

    private void extractCliente(List<String> content, EstabelecimentoEntity estabelecimento) {
        boolean inDestinatario = false;
        for (int i = 0; i < content.size(); i++) {
            String line = content.get(i);
            String normalized = normalizeString(line);
            if (normalized.contains(TopicoDictionary.DESTINATARIO)) {
                inDestinatario = true;
                continue;
            }
            if (!inDestinatario) {
                continue;
            }
            if (normalized.contains(TopicoDictionary.DISCRIMINACAO)) {
                break;
            }

            if (normalized.contains("nome/razao soc")) {
                Matcher inlineMatcher = RAZAO_SOCIAL_INLINE_PATTERN.matcher(line);
                if (inlineMatcher.find()) {
                    estabelecimento.setNome(inlineMatcher.group(1).trim());
                } else {
                    String nome = extractNomeFromNextLines(content, i);
                    if (nome != null) {
                        estabelecimento.setNome(nome);
                    }
                }
            }

            if (normalized.contains("cnpj/cpf")) {
                String cnpj = getCnpj(line);
                if (cnpj == null) {
                    cnpj = findCnpjNearLine(content, i);
                }
                if (cnpj != null) {
                    estabelecimento.setId(cnpj);
                }
            }
        }
    }

    private String extractNomeFromNextLines(List<String> content, int labelIndex) {
        int end = Math.min(content.size(), labelIndex + NEAR_LINE_SCAN);
        for (int i = labelIndex + 1; i < end; i++) {
            String line = content.get(i).trim();
            if (line.isBlank()) {
                continue;
            }
            Matcher matcher = RAZAO_SOCIAL_NEXT_LINE_PATTERN.matcher(line);
            if (matcher.find()) {
                return matcher.group(1).trim();
            }
            String normalized = normalizeString(line);
            if (normalized.startsWith("endereco") || normalized.startsWith("cnpj")) {
                break;
            }
        }
        return null;
    }

    private String findCnpjNearLine(List<String> content, int labelIndex) {
        int end = Math.min(content.size(), labelIndex + NEAR_LINE_SCAN);
        for (int i = labelIndex + 1; i < end; i++) {
            String cnpj = getCnpj(content.get(i));
            if (cnpj != null && cnpj.length() == 14) {
                return cnpj;
            }
        }
        return null;
    }

    private void extractValorTotal(List<String> content, NotaCobrancaEntity nota) {
        for (int i = 0; i < content.size(); i++) {
            String normalized = normalizeString(content.get(i));
            if (!normalized.contains(TopicoDictionary.VALOR_TOTAL)) {
                continue;
            }

            double valor = extractMoneyFromLine(content.get(i));
            if (valor <= 0) {
                int end = Math.min(content.size(), i + NEAR_LINE_SCAN);
                for (int j = i + 1; j < end; j++) {
                    valor = extractMoneyFromLine(content.get(j));
                    if (valor > 0) {
                        break;
                    }
                }
            }

            if (valor > 0) {
                nota.setValorTotal(valor);
                return;
            }
        }
    }

    private double extractMoneyFromLine(String line) {
        if (line == null || line.isBlank()) {
            return 0;
        }
        String trimmed = line.trim();
        Matcher trailingMatcher = Pattern.compile("([\\d.,]+)\\s*$").matcher(trimmed);
        if (trailingMatcher.find() && normalizeString(trimmed).contains("valor total")) {
            return convertValueToDouble(trailingMatcher.group(1), 2);
        }
        if (MONEY_LINE_PATTERN.matcher(trimmed).matches()) {
            return convertValueToDouble(trimmed, 2);
        }
        String[] parts = trimmed.split("\\s+");
        for (int i = parts.length - 1; i >= 0; i--) {
            if (MONEY_LINE_PATTERN.matcher(parts[i]).matches()) {
                double valor = convertValueToDouble(parts[i], 2);
                if (valor > 0) {
                    return valor;
                }
            }
        }
        return 0;
    }

    private void extractOutrasInformacoes(List<String> content,
                                          String fullText,
                                          NotaCobrancaEntity nota,
                                          DateTimeFormatter dateFormat) {
        Matcher pedidoMatcher = PEDIDO_CLIENTE_PATTERN.matcher(fullText);
        if (pedidoMatcher.find()) {
            nota.setPedidoCliente(pedidoMatcher.group(1).trim());
        }

        Matcher periodoInicialMatcher = PERIODO_INICIAL_PATTERN.matcher(fullText);
        if (periodoInicialMatcher.find()) {
            nota.setPeriodoInicial(parseShortDate(periodoInicialMatcher.group(1), dateFormat));
        }

        Matcher periodoFinalMatcher = PERIODO_FINAL_PATTERN.matcher(fullText);
        if (periodoFinalMatcher.find()) {
            nota.setPeriodoFinal(parseShortDate(periodoFinalMatcher.group(1), dateFormat));
        }

        Matcher contratoMatcher = CONTRATO_INLINE_PATTERN.matcher(fullText);
        if (contratoMatcher.find()) {
            nota.setNumeroContrato(contratoMatcher.group(1).trim());
        } else {
            nota.setNumeroContrato(extractContratoFromNextLines(content));
        }
    }

    private String extractContratoFromNextLines(List<String> content) {
        for (int i = 0; i < content.size(); i++) {
            String normalized = normalizeString(content.get(i));
            if (!normalized.contains("contrato")) {
                continue;
            }
            Matcher inlineMatcher = CONTRATO_INLINE_PATTERN.matcher(content.get(i));
            if (inlineMatcher.find()) {
                return inlineMatcher.group(1).trim();
            }
            int end = Math.min(content.size(), i + 3);
            for (int j = i + 1; j < end; j++) {
                String line = content.get(j).trim();
                Matcher numberMatcher = Pattern.compile("^(\\d{6,})").matcher(line);
                if (numberMatcher.find()) {
                    return numberMatcher.group(1);
                }
            }
        }
        return null;
    }

    private LocalDate parseShortDate(String value, DateTimeFormatter fullFormat) {
        if (value == null || value.isBlank()) {
            return null;
        }
        Matcher shortMatcher = DATE_SHORT_PATTERN.matcher(value);
        if (shortMatcher.find()) {
            String[] parts = shortMatcher.group(1).split("/");
            if (parts.length == 3) {
                String year = parts[2].length() == 2 ? "20" + parts[2] : parts[2];
                String normalized = parts[0] + "/" + parts[1] + "/" + year;
                return LocalDate.parse(normalized, fullFormat);
            }
        }
        Matcher fullMatcher = DATE_PATTERN.matcher(value);
        if (fullMatcher.find()) {
            return LocalDate.parse(fullMatcher.group(1), fullFormat);
        }
        return null;
    }

    private void extractItens(List<String> content, List<NotaCobrancaItemEntity> itens) {
        boolean inDiscriminacao = false;

        for (int i = 0; i < content.size(); i++) {
            String line = content.get(i);
            String normalized = normalizeString(line);

            if (normalized.contains(TopicoDictionary.DISCRIMINACAO)) {
                inDiscriminacao = true;
                continue;
            }
            if (!inDiscriminacao) {
                continue;
            }
            if (normalized.contains(TopicoDictionary.VALOR_TOTAL)) {
                break;
            }
            if (isItemHeaderLine(normalized)) {
                continue;
            }

            String trimmed = line.trim();
            Matcher inlineMatcher = ITEM_LINE_INLINE_PATTERN.matcher(trimmed);
            if (inlineMatcher.find()) {
                itens.add(buildItem(
                        Integer.parseInt(inlineMatcher.group(1)),
                        inlineMatcher.group(2).trim(),
                        inlineMatcher.group(3),
                        inlineMatcher.group(4),
                        inlineMatcher.group(5)
                ));
                continue;
            }

            Matcher startMatcher = ITEM_START_PATTERN.matcher(trimmed);
            if (!startMatcher.matches()) {
                continue;
            }

            int numeroItem = Integer.parseInt(startMatcher.group(1));
            StringBuilder descricao = new StringBuilder(startMatcher.group(2).trim());
            List<String> valores = new ArrayList<>();
            int j = i + 1;

            while (j < content.size()) {
                String nextLine = content.get(j).trim();
                String nextNormalized = normalizeString(nextLine);

                if (nextNormalized.contains(TopicoDictionary.VALOR_TOTAL)) {
                    break;
                }
                if (ITEM_START_PATTERN.matcher(nextLine).matches()) {
                    break;
                }
                if (isItemHeaderLine(nextNormalized)) {
                    j++;
                    continue;
                }

                if (valores.size() < 3 && isMoneyToken(nextLine)) {
                    valores.add(nextLine);
                    j++;
                    continue;
                }

                if (valores.size() >= 3 && !nextLine.isBlank()) {
                    descricao.append(" ").append(nextLine);
                    j++;
                    continue;
                }

                if (!nextLine.isBlank()) {
                    descricao.append(" ").append(nextLine);
                }
                j++;
            }

            if (valores.size() >= 3) {
                itens.add(buildItem(
                        numeroItem,
                        descricao.toString().trim(),
                        valores.get(0),
                        valores.get(1),
                        valores.get(2)
                ));
            }
            i = j - 1;
        }
    }

    private boolean isItemHeaderLine(String normalized) {
        return normalized.equals("item")
                || normalized.contains("quantidade")
                || normalized.contains("val.unit")
                || normalized.contains("total r$");
    }

    private boolean isMoneyToken(String line) {
        return MONEY_LINE_PATTERN.matcher(line.trim()).matches();
    }

    private NotaCobrancaItemEntity buildItem(int numeroItem,
                                             String descricao,
                                             String quantidade,
                                             String valorUnitario,
                                             String valorTotal) {
        NotaCobrancaItemEntity item = new NotaCobrancaItemEntity();
        item.setNumeroItem(numeroItem);
        item.setDescricao(descricao);
        item.setQuantidade(convertValueToDouble(quantidade, 6));
        item.setValorUnitario(convertValueToDouble(valorUnitario, 2));
        item.setValorTotal(convertValueToDouble(valorTotal, 2));
        return item;
    }
}

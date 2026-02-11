package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City3507506Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4307708Dictionary;
import br.com.onebyone.auto4doc.messaging.dictionary.City4318705Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4307708Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.DATA_HORA_EMISSAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.DATA_HORA_EMISSAO)) {
                String dataHora = normalizeString(content.get(i + 4)).replace(" as ", " ");
                try {
                    nfse.setDhEmissao(LocalDateTime.parse(dataHora, dateFormat));
                    indexVisited.add(i + 4);
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.CODIGO_VERIFICACAO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i + 4));
                indexVisited.add(i + 4);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.PRESTADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4307708Dictionary.TOMADOR_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String normalizeString = normalizeString(content.get(line));

                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            prestador.setId(cnpj);
                            nfse.setPrestador(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    if (normalizeString.startsWith(City4307708Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(":")[1]);
                    }

                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.TOMADOR_SERVICOS)) {
                int line = i + 1;
                boolean cnpjExtracted = false;
                while (TextSimilarityComparator.findSimilarity(City4307708Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent) < THRESHOLD_COMPARISON) {
                    String normalizeString = normalizeString(content.get(line));
                    if (normalizeString.startsWith(City4307708Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        estabelecimento.setNome(strings[1].stripLeading());
                    }

                    // Usa regexpara identificar o CNPJ
                    if (!cnpjExtracted) {
                        String cnpj = getCnpj(content.get(line));
                        if (cnpj != null){
                            cnpj = cnpj.replaceAll("[^0-9]", "");
                            estabelecimento.setId(cnpj);
                            nfse.setEstabelecimento(cnpj);

                            cnpjExtracted = true;
                        }
                    }

                    indexVisited.add(line);

                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                    line++;
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City4307708Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.DISCRIMINACAO_SERVICOS)) {
                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City4307708Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append("\n");
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
                continue;
            }

            if (normalizedContent.contains(City4307708Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 9)));
                indexVisited.add(i + 9);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.ALIQUOTA_ISSQN)) {
                String aliquota = content.get(i + 6).replace("(x)","");
                nfse.setAliqIss(convertValueToDouble(aliquota));
                indexVisited.add(i + 6);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.VALOR_ISS)) {
                String valorIss = content.get(i + 6).replace("(=)","");
                nfse.setValorIss(convertValueToDouble(valorIss));
                indexVisited.add(i + 6);
                continue;
            }

            if (normalizedContent.startsWith(City4307708Dictionary.ISS_RETIDO)) {
                double valorIssRetido = convertValueToDouble(content.get(i + 8));
                nfse.setIssRetido(valorIssRetido > 0 ? "S" : "N");
                continue;
            }

            if (normalizedContent.startsWith(City4307708Dictionary.CODIGO_SERVICO)) {
                if (normalizedContent.matches("[0-9]+")) {
                    String codigoServico = getCodigoServico(normalizedContent);
                    if (codigoServico != null){
                        nfse.setServico(codigoServico);
                        nfse.setServicoLC116(codigoServico);
                    }
                } else {
                    String codigoServico = getCodigoServico(content.get(i + 1));
                    if (codigoServico != null){
                        nfse.setServico(codigoServico);
                        nfse.setServicoLC116(codigoServico);
                    }
                }
                continue;
            }

            if (normalizedContent.startsWith(City4307708Dictionary.RETENCOES)) {
                String retencoes = content.get(i + 1);
                String[] valoresRetencoes = retencoes.split(";");

                for (String valor : valoresRetencoes) {
                    valor = valor.trim(); // Remove espaços em branco ao redor
                    if (valor.equals("PIS:")) {
                        valor = content.get(i + 2);
                        valoresRetencoes = valor.split(";");

                        if (valoresRetencoes.length > 0 && valor.startsWith("R$")) {
                            nfse.setValorPis(convertValueToDouble(valoresRetencoes[0].replace("R$", "").trim()));
                        }

                        // Identifica e converte o valor de Cofins (segundo valor)
                        if (valoresRetencoes.length > 1 && valoresRetencoes[1].contains("COFINS:")) {
                            if (!valoresRetencoes[1].contains("R$")) {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS: $", "").trim()));
                            } else {
                                nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS: R$", "").trim()));
                            }
                        }

                        if (valoresRetencoes.length > 2 && valoresRetencoes[2].contains("CSLL:")) {
                            nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL: R$", "").trim()));
                        }

                        if (valoresRetencoes.length > 3 && valoresRetencoes[3].contains("IRRF:")) {
                            nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[3].replace("IRRF: R$", "").trim()));
                        }

                        if (valoresRetencoes.length > 4 && valoresRetencoes[4].contains("INSS:")) {
                            nfse.setValorInss(convertValueToDouble(valoresRetencoes[4].replace("INSS: R$", "").trim()));
                        }
                        break;
                    }

                    if (valoresRetencoes.length > 0 && valor.startsWith("PIS:")) {
                        nfse.setValorPis(convertValueToDouble(valoresRetencoes[0].replace("PIS: R$", "").trim()));
                    }

                    if (valoresRetencoes.length > 1 && valoresRetencoes[1].contains("COFINS:")) {
                        if (!valoresRetencoes[1].contains("R$")) {
                            nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS: $", "").trim()));
                        }
                        nfse.setValorCofins(convertValueToDouble(valoresRetencoes[1].replace("COFINS: R$", "").trim()));
                    }

                    if (valoresRetencoes.length > 2 && valoresRetencoes[2].contains("CSLL:")) {
                        nfse.setValorCsll(convertValueToDouble(valoresRetencoes[2].replace("CSLL: R$", "").trim()));
                    }

                    if (valoresRetencoes.length > 3 && valoresRetencoes[3].contains("IRRF:")) {
                        nfse.setValorIrrf(convertValueToDouble(valoresRetencoes[3].replace("IRRF: R$", "").trim()));
                    }

                    if (valoresRetencoes.length > 4 && valoresRetencoes[4].contains("INSS:")) {
                        nfse.setValorInss(convertValueToDouble(valoresRetencoes[4].replace("INSS: R$", "").trim()));
                    }
                }
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.ESTEIO.getCityCode(),
                        AvailableCities.ESTEIO.getName(),
                        AvailableCities.ESTEIO.getUf(),
                        null));
    }
}

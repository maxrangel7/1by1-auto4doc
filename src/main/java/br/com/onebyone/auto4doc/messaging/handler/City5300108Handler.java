package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City5300108Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.DateValidatorUsingDateTimeFormatter;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City5300108Handler implements CityHandler {
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        nfse.setCancelada("N");
        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.NUMERO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(content.get(i + 2));
                indexVisited.add(i + 2);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.PRESTADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.PRESTADOR_SERVICOS)) {
                prestador.setNome(content.get(i + 3));

                int numberOfLines = i + 15;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizeString = normalizeString(content.get(line));
                    if (normalizeString.contains(City5300108Dictionary.PRESTADOR_CPF_CNPJ)) {
                        String[] strings = normalizeString.split(" ");
                        String cpfCnpj;
                        if (strings.length > 4) {
                            cpfCnpj = normalizeString.split(" ")[4].replaceAll("[^0-9]", "");
                        } else {
                            cpfCnpj = content.get(line + 2).replaceAll("[^0-9]", "");
                        }
                        prestador.setId(cpfCnpj);
                        nfse.setPrestador(cpfCnpj);
                    } else if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.DATA_HORA_EMISSAO, normalizeString) > THRESHOLD_COMPARISON) {
                        int totalLines = line + 4;
                        for (int index = line + 1; index <= totalLines; index++) {
                            DateValidatorUsingDateTimeFormatter validatorUsingDateTimeFormatter =
                                    new DateValidatorUsingDateTimeFormatter(dateFormat);
                            if (validatorUsingDateTimeFormatter.isValid(content.get(index))) {
                                nfse.setDhEmissao(LocalDate.parse(content.get(index), dateFormat).atStartOfDay());
                                break;
                            }

                        }
                    } else if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.CODIGO_VERIFICACAO, normalizeString) > THRESHOLD_COMPARISON) {
                        int totalLines = line + 4;
                        for (int index = line + 1; index <= totalLines; index++) {
                            String s = content.get(index);
                            if (s.matches("^[A-Z0-9]+$")) {
                                nfse.setCodigoVerificacao(content.get(index));
                                break;
                            }
                        }
                        // nfse.setCodigoVerificacao(content.get(line + 3));
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(prestador.getNome())
                            && StringUtils.hasLength(prestador.getId())
                            && nfse.getDhEmissao() != null
                            && StringUtils.hasLength(nfse.getCodigoVerificacao())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 20;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizeString = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.RAZAO_SOCIAL, normalizeString) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line - 1));
                    } else if (normalizeString.startsWith(City5300108Dictionary.TOMADOR_CPF_CNPJ)) {
                        String[] strings = normalizeString.split(":");
                        String cpfCnpj;
                        if (strings.length > 1) {
                            cpfCnpj = strings[1].replaceAll("[^0-9]", "");
                        } else {
                            cpfCnpj = content.get(line + 1).replaceAll("[^0-9]", "");
                        }
                        estabelecimento.setId(cpfCnpj);
                        nfse.setEstabelecimento(cpfCnpj);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if ((TextSimilarityComparator.findSimilarity(City5300108Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

                StringBuilder discriminacao = new StringBuilder();
                int line = i + 1;
                while (!(normalizeString(content.get(line)).startsWith(City5300108Dictionary.DISCRIMINACAO_SERVICOS_LIMITE))) {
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

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.VALOR_LIQUIDO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.VALOR_LIQUIDO_NOTA)) {
                nfse.setValorNota(convertValueToDouble(content.get(i + 8)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.VALOR_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.VALOR_SERVICO)) {
                nfse.setValorServico(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.ALIQUOTA_ISSQN, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.ALIQUOTA_ISSQN)) {
                nfse.setAliqIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.VALOR_ISS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.VALOR_ISS)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.DEDUCOES, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.DEDUCOES)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 7)));
                indexVisited.add(i + 7);
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.ISS_RETIDO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.ISS_RETIDO)) {
                if (ConvertValues.normalizeString(content.get(i + 7)).equals("nao")){
                    nfse.setIssRetido("N");
                } else {
                    nfse.setIssRetido("S");
                }
                indexVisited.add(i + 7);
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.SERVICO_LC116, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.SERVICO_LC116)) {
                nfse.setServicoLC116(content.get(i + 5));
                indexVisited.add(i + 5);
            }

            if (TextSimilarityComparator.findSimilarity(City5300108Dictionary.SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City5300108Dictionary.SERVICO)) {
                nfse.setServico(content.get(i + 5).split(" ")[1]);
            }
        }
        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.DISTRITO_FEDERAL.getCityCode(),
                        AvailableCities.DISTRITO_FEDERAL.getName(),
                        AvailableCities.DISTRITO_FEDERAL.getUf(),
                        null));
    }
}

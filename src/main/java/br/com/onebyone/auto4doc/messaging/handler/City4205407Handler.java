package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City4205407Dictionary;
import br.com.onebyone.auto4doc.messaging.model.OrdemCompra;
import br.com.onebyone.auto4doc.util.TextSimilarityComparator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.convertValueToDouble;
import static br.com.onebyone.auto4doc.messaging.handler.ConvertValues.normalizeString;

@Slf4j
public class City4205407Handler implements CityHandler{
    @Override
    public boolean handle(List<String> content, NFSeEntity nfse, PrestadorEntity prestador, EstabelecimentoEntity estabelecimento) {
        setCity(nfse);
        DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy");

        Set<Integer> indexVisited = new HashSet<>();
        Set<String> labelVisited = new HashSet<>();

        boolean isInvoice = false;

        prestador.setNome(content.get(0));

        for (int i = 0; i < content.size(); i++) {
            String normalizedContent = normalizeString(content.get(i));
            if (!indexVisited.add(i)) {
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.NOTA_FISCAL_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.NOTA_FISCAL_SERVICOS)) {
                isInvoice = true;
            }

            if (normalizedContent.startsWith(City4205407Dictionary.NUMERO_NOTA)) {
                nfse.setNumeroNota(normalizedContent.split(":")[1].replaceAll("[^0-9]", ""));
                nfse.setCancelada("N");
                continue;
            }

            if (normalizedContent.startsWith(City4205407Dictionary.DATA_EMISSAO)) {
                try {
                    nfse.setDhEmissao(LocalDate.parse(normalizedContent.split(":")[1].replaceAll("^\\s+", ""), dateTimeFormatter).atStartOfDay());
                } catch (Exception e) {
                    log.error(e.getMessage());
                }
                continue;
            }

            if (normalizedContent.startsWith(City4205407Dictionary.CODIGO_VERIFICACAO)) {
                nfse.setCodigoVerificacao(content.get(i).split(":")[1].replaceAll("^\\s+", ""));
                continue;
            }

            if (normalizedContent.startsWith(City4205407Dictionary.CPF_CNPJ_PRESTADOR)) {
                String cpfCnpj = normalizedContent.split(":")[1].replaceAll("[^0-9]", "");
                prestador.setId(cpfCnpj);
                nfse.setPrestador(cpfCnpj);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 19;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.RAZAO_SOCIAL, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        estabelecimento.setNome(content.get(line + 2));
                        indexVisited.add(line + 2);
                    } else if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.CPF_CNPJ_TOMADOR, ConvertValues.normalizeString(content.get(line))) > THRESHOLD_COMPARISON) {
                        String cpfCnpj = content.get(line + 5).replaceAll("[^0-9]", "");
                        estabelecimento.setId(cpfCnpj);
                        nfse.setEstabelecimento(cpfCnpj);
                        indexVisited.add(line + 5);
                    }
                    indexVisited.add(line);
                    if (StringUtils.hasLength(estabelecimento.getNome()) && StringUtils.hasLength(estabelecimento.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.DADOS_SERVICO, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.DADOS_SERVICO)) {
                StringBuilder discriminacao = new StringBuilder();

                // Trata a primeira linha do bloco DADOS_SERVICO
                int numberOfLines = i + 14;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizedString = normalizeString(content.get(line));
                    if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.CODIGO_SERVICO, normalizedString) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.CODIGO_SERVICO)) {
                        nfse.setServico(content.get(line + 7));
                        indexVisited.add(line + 7);
                    }

                    if ((TextSimilarityComparator.findSimilarity(City4205407Dictionary.DESCRICAO_SERVICOS, normalizedString) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.DESCRICAO_SERVICOS))) {
                        discriminacao.append(content.get(line + 7)).append(System.lineSeparator());
                        indexVisited.add(line + 7);
                    }

                    if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.ISS_ALIQUOTA, normalizedString) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.ISS_ALIQUOTA)) {
                        nfse.setAliqIss(convertValueToDouble(content.get(line + 7)));
                        indexVisited.add(line + 7);
                    }
                    indexVisited.add(line);
                }

                // Complementa descricao do servico
                int line = numberOfLines + 1;
                while (!(normalizeString(content.get(line)).contains(City4205407Dictionary.CALCULO_IMPOSTO))) {
                    // Get ordem compra
                    OrdemCompra ordemCompra = getOrdemCompra(content.get(line));
                    if (ordemCompra != null){
                        nfse.setOrdemServico(ordemCompra.getNumero());
                        nfse.setOrdemServicoLinha(ordemCompra.getLinha());
                    }

                    discriminacao.append(content.get(line));
                    discriminacao.append(System.lineSeparator());
                    indexVisited.add(line);
                    line++;
                }
                nfse.setDescricao(discriminacao.toString());
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.ISS_VALOR, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.ISS_VALOR)) {
                nfse.setValorIss(convertValueToDouble(content.get(i + 5)));
                indexVisited.add(i + 5);
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4205407Dictionary.VALOR_SERVICO_NOTA, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4205407Dictionary.VALOR_SERVICO_NOTA)) {
                double valor = convertValueToDouble(content.get(i + 5));
                nfse.setValorServico(valor);
                nfse.setValorNota(valor);
                indexVisited.add(i + 5);
            }
        }

        return isInvoice;
    }

    @Override
    public void setCity(NFSeEntity nfse) {
        nfse.setMunicipio(
                new MunicipioEntity(
                        AvailableCities.FLORIANOPOLIS.getCityCode(),
                        AvailableCities.FLORIANOPOLIS.getName(),
                        AvailableCities.FLORIANOPOLIS.getUf(),
                        null));
    }
}


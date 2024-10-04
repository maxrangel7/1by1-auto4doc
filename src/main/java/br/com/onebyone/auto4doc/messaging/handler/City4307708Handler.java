package br.com.onebyone.auto4doc.messaging.handler;

import br.com.onebyone.auto4doc.db.entity.EstabelecimentoEntity;
import br.com.onebyone.auto4doc.db.entity.MunicipioEntity;
import br.com.onebyone.auto4doc.db.entity.NFSeEntity;
import br.com.onebyone.auto4doc.db.entity.PrestadorEntity;
import br.com.onebyone.auto4doc.messaging.dictionary.City4307708Dictionary;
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
                int numberOfLines = i + 8;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizeString = normalizeString(content.get(line));
                    if (normalizeString.startsWith(City4307708Dictionary.CPF_CNPJ)) {
                        String cpfCnpj = normalizeString.split(":")[1].replaceAll("[^0-9]", "");
                        prestador.setId(cpfCnpj);
                        nfse.setPrestador(cpfCnpj);
                    } else if (normalizeString.startsWith(City4307708Dictionary.RAZAO_SOCIAL)) {
                        prestador.setNome(content.get(line).split(":")[1]);
                    }
                    if (StringUtils.hasLength(prestador.getNome()) && StringUtils.hasLength(prestador.getId())) {
                        break;
                    }
                }
                continue;
            }

            if (TextSimilarityComparator.findSimilarity(City4307708Dictionary.TOMADOR_SERVICOS, normalizedContent) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.TOMADOR_SERVICOS)) {
                int numberOfLines = i + 7;
                for (int line = i + 1; line <= numberOfLines; line++) {
                    String normalizeString = normalizeString(content.get(line));
                    if (normalizeString.startsWith(City4307708Dictionary.RAZAO_SOCIAL)) {
                        String[] strings = content.get(line).split(":");
                        estabelecimento.setNome(strings[1].stripLeading());
                    } else if (normalizeString.startsWith(City4307708Dictionary.CPF_CNPJ)) {
                        String cpfCnpj = normalizeString.split(":")[1].replaceAll("[^0-9]", "");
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

            if ((TextSimilarityComparator.findSimilarity(City4307708Dictionary.DISCRIMINACAO_SERVICOS, normalizedContent)) > THRESHOLD_COMPARISON && labelVisited.add(City4307708Dictionary.DISCRIMINACAO_SERVICOS)) {
                indexVisited.add(i);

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
                    nfse.setServico(normalizedContent.replaceAll("[^0-9.]", ""));
                } else {
                    nfse.setServico(content.get(i + 1).replaceAll("[^0-9.]", ""));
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

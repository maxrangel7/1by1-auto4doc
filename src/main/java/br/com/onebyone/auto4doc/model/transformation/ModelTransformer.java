package br.com.onebyone.auto4doc.model.transformation;

public interface ModelTransformer<S extends SourceModel, D extends DestinationModel> {
    D transform(S source);
}

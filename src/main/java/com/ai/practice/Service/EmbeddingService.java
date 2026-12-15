package com.ai.practice.Service;

import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;

@Service
public class EmbeddingService {

        private final EmbeddingModel embeddingModel;

        public EmbeddingService(EmbeddingModel embeddingModel) {
            this.embeddingModel = embeddingModel;
        }

//    Embedding Generation
        public float[] createVector(String text) {
            float[] vectors= embeddingModel.embed(text);
            System.out.println(vectors.length);
            return vectors;
        }

}

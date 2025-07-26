from optimum.onnxruntime import ORTModelForSequenceClassification
from transformers import AutoTokenizer, pipeline

class EmotionAnalyzer:
    def __init__(self, model_dir):
        self.model = ORTModelForSequenceClassification.from_pretrained(model_dir)
        self.tokenizer = AutoTokenizer.from_pretrained(model_dir)
        self.id2korlabel = {
            0: '공포',
            1: '놀람',
            2: '분노',
            3: '슬픔',
            4: '중립',
            5: '행복',
            6: '혐오'
        }
        self.classifier = pipeline(
            "text-classification",
            model=self.model,
            tokenizer=self.tokenizer,
            device=-1,
            return_all_scores=True
        )

    def analyze_text(self, text):
        results = self.classifier(text)[0]
        scores = []
        for r in results:
            if isinstance(r['label'], str) and r['label'].startswith('LABEL_'):
                label_idx = int(r['label'].replace('LABEL_', ''))
            else:
                label_idx = int(r['label'])
            kor_label = self.id2korlabel[label_idx]
            score = r['score']
            scores.append((kor_label, score))
        top_label, top_score = max(scores, key=lambda x: x[1])
        return top_label, top_score, scores

    def analyze_conversations(self, conversations, speaker):
        texts = [utt["text"] for utt in conversations if utt["speaker"] == speaker]
        if not texts:
            return None, None, []
        full_text = " ".join(texts)
        return self.analyze_text(full_text)

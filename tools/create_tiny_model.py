# /// script
# requires-python = ">=3.11"
# dependencies = ["onnx>=1.20,<2", "tokenizers>=0.21,<1"]
# ///
"""Create the tiny model used by the Java unit tests.

Run with: uv run tools/create_tiny_model.py

It has the same inputs and outputs as the real model, but only looks for the word
"attack". Its tokenizer file asks for two things the service must switch off:

- padding with the attack token, which would make every short text look like an attack
- cutting text after 8 tokens, which would hide an attack further on
"""

from pathlib import Path

from onnx import TensorProto, checker, helper, save
from tokenizers import Tokenizer
from tokenizers.models import WordLevel
from tokenizers.normalizers import Lowercase
from tokenizers.pre_tokenizers import Whitespace
from tokenizers.processors import TemplateProcessing

FOLDER = Path(__file__).parent.parent / "service/src/test/resources/tiny-model"
VOCABULARY = {"[UNK]": 0, "[CLS]": 1, "[SEP]": 2, "attack": 3}
ATTACK_ID = VOCABULARY["attack"]


def create_tokenizer() -> Tokenizer:
    tokenizer = Tokenizer(WordLevel(VOCABULARY, unk_token="[UNK]"))
    tokenizer.normalizer = Lowercase()
    tokenizer.pre_tokenizer = Whitespace()
    tokenizer.post_processor = TemplateProcessing(
        single="[CLS] $A [SEP]", special_tokens=[("[CLS]", 1), ("[SEP]", 2)]
    )
    tokenizer.enable_padding(length=16, pad_id=ATTACK_ID, pad_token="attack")
    tokenizer.enable_truncation(max_length=8)
    return tokenizer


def create_model():
    """Output logits [-2, 2] when the attack token is present, and [2, -2] otherwise."""
    shape = ["batch", "tokens"]
    graph = helper.make_graph(
        name="tiny-detector",
        inputs=[
            helper.make_tensor_value_info("input_ids", TensorProto.INT64, shape),
            helper.make_tensor_value_info("attention_mask", TensorProto.INT64, shape),
        ],
        outputs=[
            helper.make_tensor_value_info("logits", TensorProto.FLOAT, ["batch", 2])
        ],
        initializer=[
            helper.make_tensor("attack_id", TensorProto.INT64, [], [ATTACK_ID]),
            helper.make_tensor("axis", TensorProto.INT64, [1], [1]),
            helper.make_tensor("scale", TensorProto.FLOAT, [2], [-4.0, 4.0]),
            helper.make_tensor("offset", TensorProto.FLOAT, [2], [2.0, -2.0]),
        ],
        nodes=[
            helper.make_node("Equal", ["input_ids", "attack_id"], ["matches"]),
            helper.make_node("Cast", ["matches"], ["flags"], to=TensorProto.INT64),
            helper.make_node("Mul", ["flags", "attention_mask"], ["visible"]),
            helper.make_node("ReduceMax", ["visible", "axis"], ["found"], keepdims=1),
            helper.make_node("Cast", ["found"], ["found_float"], to=TensorProto.FLOAT),
            helper.make_node("Mul", ["found_float", "scale"], ["scaled"]),
            helper.make_node("Add", ["scaled", "offset"], ["logits"]),
        ],
    )
    model = helper.make_model(
        graph, opset_imports=[helper.make_opsetid("", 18)], ir_version=10
    )
    checker.check_model(model, full_check=True)
    return model


if __name__ == "__main__":
    FOLDER.mkdir(parents=True, exist_ok=True)
    tokenizer_json = create_tokenizer().to_str(pretty=True) + "\n"
    (FOLDER / "tokenizer.json").write_text(
        tokenizer_json, encoding="utf-8", newline="\n"
    )
    save(create_model(), FOLDER / "model.onnx")
    print(f"Created the tiny model in {FOLDER}")

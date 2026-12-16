#!/usr/bin/env python3
"""
SafeScan Machine Learning Model Converter Script
Converts a trained scikit-learn RandomForestClassifier (.pkl)
into an ONNX model (.onnx) for local offline Android inference using ONNX Runtime.

Input Features (8 features in exact order):
1. received_count
2. sent_count
3. unique_senders
4. unique_receivers
5. big_received_count
6. big_sent_count
7. distinct_big_sent_amounts
8. max_sent_in_one_day
"""

import argparse
import os
import sys
import pickle
import numpy as np

def convert_pkl_to_onnx(input_path, output_path):
    if not os.path.exists(input_path):
        print(f"Error: Input model file '{input_path}' not found.", file=sys.stderr)
        sys.exit(1)

    print(f"Loading pickle model from: {input_path}")
    with open(input_path, "rb") as f:
        model = pickle.load(f)

    print(f"Model class loaded: {type(model).__name__}")
    n_features = getattr(model, 'n_features_in_', 8)
    feature_names = getattr(model, 'feature_names_in_', [
        'received_count', 'sent_count', 'unique_senders', 'unique_receivers',
        'big_received_count', 'big_sent_count', 'distinct_big_sent_amounts', 'max_sent_in_one_day'
    ])
    print(f"Model expects {n_features} features: {feature_names}")

    try:
        import skl2onnx
        from skl2onnx import convert_sklearn
        from skl2onnx.common.data_types import FloatTensorType
    except ImportError:
        print("Error: 'skl2onnx' is required. Install via: pip install skl2onnx onnx", file=sys.stderr)
        sys.exit(1)

    initial_type = [('float_input', FloatTensorType([None, n_features]))]

    print("Converting model to ONNX format...")
    onnx_model = convert_sklearn(model, initial_types=initial_type, target_opset=12)

    os.makedirs(os.path.dirname(os.path.abspath(output_path)), exist_ok=True)
    with open(output_path, "wb") as f:
        f.write(onnx_model.SerializeToString())

    print(f"Successfully converted model to: {output_path}")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Convert SafeScan .pkl ML model to ONNX for Android.")
    parser.add_argument("--input", default="android-app/app/src/main/java/com/safescan/android/ml/random_forest.pkl", help="Path to input .pkl file")
    parser.add_argument("--output", default="android-app/app/src/main/assets/models/safescan_risk_model.onnx", help="Path to output .onnx file")
    args = parser.parse_args()

    convert_pkl_to_onnx(args.input, args.output)

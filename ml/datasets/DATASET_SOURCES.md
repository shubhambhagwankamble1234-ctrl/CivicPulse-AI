# CivicPulse AI - Dataset Sources

## 1. RDD2022

Official repository:
https://github.com/sekilab/RoadDamageDetector

Paper:
https://arxiv.org/abs/2209.08538

Annotation format: Pascal VOC XML
License: CC BY-SA 4.0

Classes:
- D00: Longitudinal crack
- D10: Transverse crack
- D20: Alligator crack
- D40: Pothole

## 2. TACO

Official repository:
https://github.com/pedropro/TACO

Dataset:
https://zenodo.org/records/3354286

Annotation format: COCO JSON

Important:
Check image-specific licenses before using images.
Merge suitable waste categories into garbage.

## Target YOLO Classes

0: pothole
1: longitudinal_crack
2: transverse_crack
3: alligator_crack
4: garbage
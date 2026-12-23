#!/usr/bin/env node
// 校验本模组的手写 JSON 资源：语言键集合、配方、战利品表、方块状态与物品模型。
// 用法：node tools/validate-resources.mjs

import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const scriptDir = path.dirname(fileURLToPath(import.meta.url));
const projectRoot = path.resolve(scriptDir, '..');
const resourcesRoot = path.join(projectRoot, 'src', 'main', 'resources');
const failures = [];
const counts = { json: 0, recipes: 0, loot: 0, blockstates: 0, itemModels: 0 };

function rel(file) {
  return path.relative(projectRoot, file).replaceAll('\\', '/');
}

function check(condition, message) {
  if (!condition) {
    failures.push(message);
  }
  return condition;
}

function listFiles(dir, suffix = null) {
  if (!fs.existsSync(dir)) {
    return [];
  }
  const result = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) {
      result.push(...listFiles(full, suffix));
    } else if (suffix === null || entry.name.endsWith(suffix)) {
      result.push(full);
    }
  }
  return result;
}

function readJson(file) {
  try {
    return JSON.parse(fs.readFileSync(file, 'utf8'));
  } catch (error) {
    failures.push(`${rel(file)}：JSON 解析失败（${error.message}）`);
    return null;
  }
}

function sameStringSet(left, right) {
  if (left.length !== right.length) {
    return false;
  }
  const sortedLeft = [...left].sort();
  const sortedRight = [...right].sort();
  return sortedLeft.every((value, index) => value === sortedRight[index]);
}

function sameList(left, right) {
  return left.length === right.length && left.every((value, index) => value === right[index]);
}

function sameNumberList(left, right) {
  return left.length === right.length
    && left.every((value, index) => typeof value === 'number' && Math.abs(value - right[index]) < 1e-9);
}

// ---------------------------------------------------------------------------
// 全部 JSON 可解析
// ---------------------------------------------------------------------------

const allJsonFiles = listFiles(resourcesRoot, '.json');
counts.json = allJsonFiles.length;
for (const file of allJsonFiles) {
  readJson(file);
}

// ---------------------------------------------------------------------------
// 语言文件：中英文键集合一致
// ---------------------------------------------------------------------------

const langDir = path.join(resourcesRoot, 'assets', 'mekars', 'lang');
const enPath = path.join(langDir, 'en_us.json');
const zhPath = path.join(langDir, 'zh_cn.json');
const enUs = fs.existsSync(enPath) ? readJson(enPath) : null;
const zhCn = fs.existsSync(zhPath) ? readJson(zhPath) : null;
if (check(enUs && typeof enUs === 'object', '缺少 assets/mekars/lang/en_us.json')) {
  if (check(zhCn && typeof zhCn === 'object', '缺少 assets/mekars/lang/zh_cn.json')) {
    const enKeys = Object.keys(enUs);
    const zhKeys = Object.keys(zhCn);
    check(sameStringSet(enKeys, zhKeys),
      `语言键集合不一致：zh_cn 缺少 [${enKeys.filter(key => !(key in zhCn)).join(', ')}]，`
      + `en_us 缺少 [${zhKeys.filter(key => !(key in enUs)).join(', ')}]`);
  }
}

// ---------------------------------------------------------------------------
// 配方
// ---------------------------------------------------------------------------

const recipeRoot = path.join(resourcesRoot, 'data', 'mekars', 'recipe');
for (const file of listFiles(recipeRoot, '.json')) {
  counts.recipes++;
  const recipe = readJson(file);
  if (!recipe) {
    continue;
  }
  const base = path.basename(file, '.json');
  const fileLabel = rel(file);

  const resultStack = recipe.result ?? recipe.output;
  const resultId = resultStack?.id;
  let expectedBase = base;
  if (base.endsWith('_from_relay')) {
    expectedBase = base.slice(0, -'_from_relay'.length);
  } else if (base.endsWith('_from_platform')) {
    expectedBase = base.slice(0, -'_from_platform'.length);
  }
  check(resultId === `mekars:${expectedBase}`,
    `${fileLabel}：产物 id 应为 mekars:${expectedBase}，实际为 ${resultId}`);

  const expectedCount = expectedBase.endsWith('source_pipe') ? 8 : 1;
  const actualCount = resultStack?.count ?? 1;
  check(actualCount === expectedCount,
    `${fileLabel}：产物数量应为 ${expectedCount}，实际为 ${actualCount}`);

  if (recipe.pattern !== undefined) {
    if (check(Array.isArray(recipe.pattern) && recipe.pattern.length > 0,
      `${fileLabel}：pattern 必须是非空数组`)) {
      const lengths = new Set(recipe.pattern.map(row => typeof row === 'string' ? row.length : -1));
      check(lengths.size === 1 && !lengths.has(-1),
        `${fileLabel}：pattern 各行长度必须一致且为字符串`);
      const keys = recipe.key ?? {};
      const usedChars = new Set(recipe.pattern.join('').replaceAll(' ', '').split(''));
      for (const char of usedChars) {
        check(Object.hasOwn(keys, char), `${fileLabel}：pattern 使用了未在 key 中定义的字符 ${char}`);
      }
    }
  }

  if (recipe.type === 'mekars:relay_upgrade') {
    check(Number.isInteger(recipe.sourceCost) && recipe.sourceCost >= 0,
      `${fileLabel}：relay_upgrade 的 sourceCost 必须是非负整数`);
    check(Array.isArray(recipe.pedestalItems) && recipe.pedestalItems.length > 0,
      `${fileLabel}：relay_upgrade 必须声明基座物品`);
    if (base.endsWith('_from_relay')) {
      check(recipe.sourceCost === 0, `${fileLabel}：from_relay 配方的 sourceCost 必须为 0`);
      const tier = base.slice(0, base.indexOf('_source_'));
      const expectedReagent = `mekars:${tier}_source_relay`;
      check(recipe.reagent?.item === expectedReagent,
        `${fileLabel}：from_relay 的 reagent 应为 ${expectedReagent}，实际为 ${recipe.reagent?.item}`);
    } else {
      check(recipe.sourceCost > 0, `${fileLabel}：普通中转器升级配方的 sourceCost 必须大于 0`);
    }
  }

  if (recipe.type === 'mekars:source_jar_upgrade') {
    check(Number.isInteger(recipe.sourceCost) && recipe.sourceCost >= 0,
      `${fileLabel}：source_jar_upgrade 的 sourceCost 必须是非负整数`);
    check(Array.isArray(recipe.pedestalItems),
      `${fileLabel}：source_jar_upgrade 的 pedestalItems 必须是数组`);
  }
}

// ---------------------------------------------------------------------------
// 战利品表与方块状态一一对应，检查模板字段与 copy_components 列表
// ---------------------------------------------------------------------------

const lootRoot = path.join(resourcesRoot, 'data', 'mekars', 'loot_table', 'blocks');
const blockstateRoot = path.join(resourcesRoot, 'assets', 'mekars', 'blockstates');
const lootFiles = listFiles(lootRoot, '.json');
const blockstateFiles = listFiles(blockstateRoot, '.json');
const lootNames = lootFiles.map(file => path.basename(file, '.json'));
const blockstateNames = blockstateFiles.map(file => path.basename(file, '.json'));
check(sameStringSet(lootNames, blockstateNames),
  `战利品表与方块状态文件集合不一致：`
  + `缺少方块状态 [${lootNames.filter(name => !blockstateNames.includes(name)).join(', ')}]，`
  + `缺少战利品表 [${blockstateNames.filter(name => !lootNames.includes(name)).join(', ')}]`);

const MACHINE_INCLUDES = [
  'mekanism:ejector',
  'mekanism:owner',
  'mekanism:redstone_control',
  'mekanism:security',
  'mekanism:side_config',
  'mekanism:upgrades',
  'mekanism:energy',
  'mekanism:items',
  'mekars:machine_state',
];
const MACHINE_SORTING_INCLUDES = [
  'mekanism:ejector',
  'mekanism:owner',
  'mekanism:redstone_control',
  'mekanism:security',
  'mekanism:side_config',
  'mekanism:sorting',
  'mekanism:upgrades',
  'mekanism:energy',
  'mekanism:items',
  'mekars:machine_state',
];
const GENERATOR_INCLUDES = MACHINE_INCLUDES.filter(component => component !== 'mekanism:items');
const JAR_INCLUDES = ['ars_nouveau:block_fill_contents'];
const MACHINE_NAMES = new Set([
  'imbuement_machine',
  'source_converter',
  'source_enchanting_room',
  'drygmy_simulator',
  'source_generator',
]);
const SORTING_SUFFIXES = ['_imbuement_factory', '_source_converter_factory'];
const MACHINE_SUFFIXES = [
  '_imbuement_factory',
  '_source_converter_factory',
  '_drygmy_simulator_factory',
  '_source_enchanting_factory',
];

function lootTemplateFor(name) {
  if (name === 'source_generator') {
    return { functions: ['minecraft:copy_name', 'minecraft:copy_components'], includes: GENERATOR_INCLUDES };
  }
  if (name.endsWith('_source_jar')) {
    return { functions: ['minecraft:copy_name', 'minecraft:copy_components'], includes: JAR_INCLUDES };
  }
  if (MACHINE_NAMES.has(name) || MACHINE_SUFFIXES.some(suffix => name.endsWith(suffix))) {
    const sorting = SORTING_SUFFIXES.some(suffix => name.endsWith(suffix));
    return {
      functions: ['minecraft:copy_name', 'minecraft:copy_components'],
      includes: sorting ? MACHINE_SORTING_INCLUDES : MACHINE_INCLUDES,
    };
  }
  return { functions: [], includes: [] };
}

for (const file of lootFiles) {
  counts.loot++;
  const loot = readJson(file);
  if (!loot) {
    continue;
  }
  const base = path.basename(file, '.json');
  const fileLabel = rel(file);
  check(loot.random_sequence === `mekars:blocks/${base}`,
    `${fileLabel}：random_sequence 应为 mekars:blocks/${base}`);
  const pool = loot.pools?.[0];
  if (check(loot.pools?.length === 1 && pool, `${fileLabel}：必须只有一个战利品池`)) {
    check(pool.rolls === 1 && pool.bonus_rolls === 0,
      `${fileLabel}：战利品池 rolls 必须为 1、bonus_rolls 必须为 0`);
    const entry = pool.entries?.[0];
    if (check(pool.entries?.length === 1 && entry, `${fileLabel}：战利品池必须只有一个条目`)) {
      check(entry.type === 'minecraft:item' && entry.name === `mekars:${base}`,
        `${fileLabel}：掉落条目应为 minecraft:item / mekars:${base}`);
    }
    check((pool.conditions ?? []).some(condition => condition.condition === 'minecraft:survives_explosion'),
      `${fileLabel}：缺少 minecraft:survives_explosion 条件`);

    const expected = lootTemplateFor(base);
    const functions = (pool.functions ?? []).map(func => func.function);
    check(sameList(functions, expected.functions),
      `${fileLabel}：函数列表应为 [${expected.functions.join(', ')}]，实际为 [${functions.join(', ')}]`);
    const copyComponents = (pool.functions ?? [])
      .filter(func => func.function === 'minecraft:copy_components');
    if (expected.includes.length === 0) {
      check(copyComponents.length === 0, `${fileLabel}：简单方块不应带 copy_components`);
    } else {
      if (check(copyComponents.length === 1 && copyComponents[0].source === 'block_entity',
        `${fileLabel}：copy_components 必须只有一个且 source 为 block_entity`)) {
        check(sameList(copyComponents[0].include ?? [], expected.includes),
          `${fileLabel}：copy_components include 列表与模板不一致`);
      }
    }
  }
}

// ---------------------------------------------------------------------------
// 方块状态：朝向旋转、模型引用与 jar fill 档位
// ---------------------------------------------------------------------------

const FACING_Y = { north: 0, east: 90, south: 180, west: 270 };

function modelFileExists(modelId) {
  if (typeof modelId !== 'string' || !modelId.startsWith('mekars:')) {
    return true;
  }
  const modelPath = modelId.slice('mekars:'.length);
  return fs.existsSync(path.join(resourcesRoot, 'assets', 'mekars', 'models', `${modelPath}.json`));
}

for (const file of blockstateFiles) {
  counts.blockstates++;
  const blockstate = readJson(file);
  if (!blockstate) {
    continue;
  }
  const base = path.basename(file, '.json');
  const fileLabel = rel(file);
  const variants = blockstate.variants;
  if (!check(variants && typeof variants === 'object' && Object.keys(variants).length > 0,
    `${fileLabel}：variants 必须是非空对象`)) {
    continue;
  }
  const variantKeys = Object.keys(variants);
  const hasFacing = variantKeys.some(key => key.includes('facing='));
  const hasActive = variantKeys.some(key => key.includes('active='));
  if (hasFacing && hasActive) {
    const expectedKeys = [];
    for (const facing of Object.keys(FACING_Y)) {
      expectedKeys.push(`facing=${facing},active=false`);
      expectedKeys.push(`facing=${facing},active=true`);
    }
    check(sameStringSet(variantKeys, expectedKeys),
      `${fileLabel}：facing × active 变体集合不完整`);
  }
  if (variantKeys.some(key => key.startsWith('fill='))) {
    const expectedKeys = Array.from({ length: 12 }, (_, index) => `fill=${index}`);
    check(sameStringSet(variantKeys, expectedKeys),
      `${fileLabel}：魔源罐 fill 变体应为 fill=0..11`);
  }
  for (const [key, variant] of Object.entries(variants)) {
    check(variant && typeof variant === 'object' && typeof variant.model === 'string',
      `${fileLabel}：变体 ${key} 缺少 model`);
    if (variant?.model) {
      check(modelFileExists(variant.model),
        `${fileLabel}：变体 ${key} 引用了不存在的模型 ${variant.model}`);
    }
    const facing = /facing=([a-z]+)/.exec(key);
    if (facing) {
      const expectedY = FACING_Y[facing[1]];
      const actualY = variant?.y ?? 0;
      check(expectedY !== undefined && actualY === expectedY,
        `${fileLabel}：变体 ${key} 的 y 旋转应为 ${expectedY ?? '未知'}，实际为 ${actualY}`);
    }
  }
}

// ---------------------------------------------------------------------------
// 物品模型：parent / overrides 引用与魔源罐阈值
// ---------------------------------------------------------------------------

const itemModelRoot = path.join(resourcesRoot, 'assets', 'mekars', 'models', 'item');
const JAR_THRESHOLDS = [0.01, 0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8, 0.9, 1.0];
for (const file of listFiles(itemModelRoot, '.json')) {
  counts.itemModels++;
  const model = readJson(file);
  if (!model) {
    continue;
  }
  const base = path.basename(file, '.json');
  const fileLabel = rel(file);
  if (model.parent) {
    check(modelFileExists(model.parent), `${fileLabel}：parent 引用了不存在的模型 ${model.parent}`);
  }
  const overrides = model.overrides ?? [];
  if (base.endsWith('_source_jar')) {
    const tier = base.slice(0, -'_source_jar'.length);
    if (check(overrides.length === JAR_THRESHOLDS.length,
      `${fileLabel}：魔源罐物品模型应有 ${JAR_THRESHOLDS.length} 个 override`)) {
      const thresholds = overrides.map(override => override.predicate?.['mekars:source']);
      check(sameNumberList(thresholds, JAR_THRESHOLDS),
        `${fileLabel}：mekars:source 阈值应为 ${JAR_THRESHOLDS.join(', ')}`);
      for (const override of overrides) {
        check(modelFileExists(override.model),
          `${fileLabel}：override 引用了不存在的模型 ${override.model}`);
        check(typeof override.model === 'string'
          && override.model.startsWith(`mekars:block/source_jar/${tier}/`),
          `${fileLabel}：override 模型 ${override.model} 不属于 ${tier} 档魔源罐`);
      }
    }
  } else {
    check(overrides.length === 0, `${fileLabel}：非魔源罐物品模型不应声明 overrides`);
  }
}

// ---------------------------------------------------------------------------
// 全部模型（含方块模型）的 mekars 命名空间 parent 可解析
// ---------------------------------------------------------------------------

for (const file of listFiles(path.join(resourcesRoot, 'assets', 'mekars', 'models'), '.json')) {
  const model = readJson(file);
  if (model?.parent && model.parent.startsWith('mekars:')) {
    check(modelFileExists(model.parent), `${rel(file)}：parent 引用了不存在的模型 ${model.parent}`);
  }
}

// ---------------------------------------------------------------------------
// 汇总
// ---------------------------------------------------------------------------

if (failures.length > 0) {
  console.error(`资源校验失败：${failures.length} 项问题`);
  for (const failure of failures) {
    console.error(`  - ${failure}`);
  }
  process.exitCode = 1;
} else {
  console.log(
    `资源校验通过：${counts.json} 个 JSON，${counts.recipes} 个配方，${counts.loot} 个战利品表，`
    + `${counts.blockstates} 个 blockstate，${counts.itemModels} 个物品模型`);
}

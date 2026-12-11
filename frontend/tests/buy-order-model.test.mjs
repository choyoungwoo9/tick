import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';
import ts from 'typescript';

const source = readFileSync(new URL('../src/buy-order-model.ts', import.meta.url), 'utf8');
const compiled = ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.ESNext, target: ts.ScriptTarget.ES2022 } });
const { estimateBuyOrder, maxBuyQuantity, positiveInteger, stepPrice } =
  await import('data:text/javascript;base64,' + Buffer.from(compiled.outputText).toString('base64'));

test('호가 구간의 경계를 오르내릴 때 각각 인접한 유효 가격으로 이동한다', () => {
  const boundaryPrices = [
    [1_999n, 2_000n, 2_005n],
    [4_995n, 5_000n, 5_010n],
    [19_990n, 20_000n, 20_050n],
    [49_950n, 50_000n, 50_100n],
    [199_900n, 200_000n, 200_500n],
    [499_500n, 500_000n, 501_000n],
  ];
  for (const [previous, boundary, next] of boundaryPrices) {
    assert.equal(stepPrice(previous, 1), boundary);
    assert.equal(stepPrice(boundary, 1), next);
    assert.equal(stepPrice(boundary, -1), previous);
    assert.equal(stepPrice(next, -1), boundary);
  }
  assert.equal(stepPrice(50_050n, 1), 50_100n);
  assert.equal(stepPrice(50_050n, -1), 50_000n);
  assert.equal(stepPrice(1n, -1), 1n);
});

test('수수료의 원 미만을 버리고 수수료까지 지불 가능한 최대 수량을 구한다', () => {
  assert.deepEqual(estimateBuyOrder(52_500n, 2n), { amount: 105_000n, fee: 15n, requiredCash: 105_015n });
  assert.equal(maxBuyQuantity(52_500n, 105_015n), 2n);
  assert.equal(maxBuyQuantity(52_500n, 105_014n), 1n);
  assert.equal(maxBuyQuantity(52_500n, 0n), 0n);
});

test('양의 정수 문자열을 정밀도 손실 없이 읽는다', () => {
  assert.equal(positiveInteger('9007199254740993'), 9007199254740993n);
  for (const invalid of ['', '0', '-1', '1.5', '1e3']) {
    assert.equal(positiveInteger(invalid), null);
  }
});

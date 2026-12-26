'use client'

import { useState } from 'react'
import { defaultSku, findSku, type OptionGroup, type Sku } from '../../data/catalog'
import { won } from '../../data/format'

// Price and sold-out state of the SKU the selected option values resolve to, and the options themselves.
export default function Options({ groups, skus }: { groups: OptionGroup[]; skus: Sku[] }) {
  const [selected, setSelected] = useState(() => defaultSku(skus).optionValueIds)
  const withValue = (group: OptionGroup, id: number) => [...selected.filter((s) => !group.values.some((v) => v.id === s)), id]
  const sku = findSku(skus, selected)

  return (
    <>
      <p className="m-0 mt-[16px] flex items-baseline gap-[8px]" aria-live="polite">
        {sku && <span className={`typo-28-bold ${sku.soldOut ? 'text-palette-gray-400' : 'text-semantic-text-strong'}`}>{won(sku.price)}</span>}
        {sku?.soldOut && <span className="typo-14-semibold text-semantic-text-secondary">Sold out</span>}
        {!sku && <span className="typo-16-semibold text-semantic-text-secondary">This combination is not available</span>}
      </p>
      {groups.map((g) => (
        <fieldset key={g.id} className="m-0 mt-[20px] border-0 p-0">
          <legend className="mb-[8px] p-0 typo-14-semibold text-semantic-text-primary">{g.name}</legend>
          <div className="flex flex-wrap gap-[8px]">
            {g.values.map((v) => {
              const target = findSku(skus, withValue(g, v.id))
              const unavailable = !target || target.soldOut
              return (
                <label
                  key={v.id}
                  className={`relative flex min-h-[44px] cursor-pointer items-center border border-solid border-semantic-border-secondary px-[16px] typo-14-medium has-checked:border-semantic-border-strong has-focus-visible:outline-2 has-focus-visible:outline-offset-2 has-focus-visible:outline-black ${unavailable ? 'text-palette-gray-400 line-through' : 'text-semantic-text-strong'}`}
                >
                  <input type="radio" name={`option-${g.id}`} className="sr-only" checked={selected.includes(v.id)} onChange={() => setSelected(withValue(g, v.id))} />
                  {v.name}
                  {unavailable && <span className="sr-only"> ({target ? 'sold out' : 'not available'})</span>}
                </label>
              )
            })}
          </div>
        </fieldset>
      ))}
    </>
  )
}

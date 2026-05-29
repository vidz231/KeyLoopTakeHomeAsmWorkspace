import {
  Select,
  SelectContent,
  SelectGroup,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'

type Option = {
  label: string
  value: string
}

type OptionSelectProps = {
  label: string
  value?: string
  placeholder?: string
  allLabel?: string
  options: Option[]
  onChange: (value?: string) => void
  className?: string
  disabled?: boolean
}

const ALL_VALUE = '__ALL__'

export function OptionSelect({
  label,
  value,
  placeholder,
  allLabel = 'All',
  options,
  onChange,
  className,
  disabled,
}: OptionSelectProps) {
  return (
    <div className={`flex flex-col gap-1 ${className ?? ''}`}>
      <span className="text-xs text-muted-foreground">{label}</span>
      <Select
        value={value ?? ALL_VALUE}
        onValueChange={(next) => onChange(next === ALL_VALUE ? undefined : String(next))}
        items={[{ label: allLabel, value: ALL_VALUE }, ...options]}
        disabled={disabled}
      >
        <SelectTrigger className="w-full bg-card">
          <SelectValue placeholder={placeholder ?? allLabel} />
        </SelectTrigger>
        <SelectContent>
          <SelectGroup>
            <SelectItem value={ALL_VALUE}>{allLabel}</SelectItem>
            {options.map((option) => (
              <SelectItem key={option.value} value={option.value}>
                {option.label}
              </SelectItem>
            ))}
          </SelectGroup>
        </SelectContent>
      </Select>
    </div>
  )
}
